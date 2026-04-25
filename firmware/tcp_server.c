#include "tcp_server.h"

#include <string.h>
#include <stdio.h>

#include "pico/cyw43_arch.h"
#include "lwip/tcp.h"
#include "lwip/err.h"
#include "lwip/pbuf.h"



static struct tcp_pcb *server_pcb = NULL;  /* listening socket   */
static struct tcp_pcb *client_pcb = NULL;  /* current client, or NULL */

/* Called when our previously-queued data has been ACKed. We do not need
 * back-pressure tracking here — DHT11 produces ~30 bytes every 2 s, which
 * fits in one segment with room to spare. */
static err_t on_sent(void *arg, struct tcp_pcb *tpcb, u16_t len) {
    (void)arg; (void)tpcb; (void)len;
    return ERR_OK;
}

/* Called when the client sends us bytes OR closes the connection (p == NULL). */
static err_t on_recv(void *arg, struct tcp_pcb *tpcb, struct pbuf *p, err_t err) {
    (void)arg; (void)err;

    if (p == NULL) {
        /* Remote side closed gracefully. Drop our side too. */
        if (client_pcb == tpcb) client_pcb = NULL;
        tcp_close(tpcb);
        return ERR_OK;
    }

    /* We do not currently use any commands from the client, but lwIP still
     * requires us to acknowledge received bytes so the TCP window can slide. */
    tcp_recved(tpcb, p->tot_len);
    pbuf_free(p);
    return ERR_OK;
}

/* Fatal connection error: lwIP has already freed the pcb for us. */
static void on_err(void *arg, err_t err) {
    (void)arg; (void)err;
    client_pcb = NULL;
}

/* New incoming connection. */
static err_t on_accept(void *arg, struct tcp_pcb *newpcb, err_t err) {
    (void)arg;
    if (err != ERR_OK || newpcb == NULL) return ERR_VAL;

    /* Single-client policy: drop any previous one. */
    if (client_pcb != NULL) {
        tcp_arg(client_pcb, NULL);
        tcp_recv(client_pcb, NULL);
        tcp_sent(client_pcb, NULL);
        tcp_err(client_pcb,  NULL);
        tcp_close(client_pcb);
    }

    client_pcb = newpcb;
    tcp_recv(newpcb, on_recv);
    tcp_sent(newpcb, on_sent);
    tcp_err(newpcb,  on_err);

    /* Disable Nagle so 30-byte status lines go out immediately rather than
     * waiting up to 200 ms to coalesce with a (non-existent) follow-up. */
    tcp_nagle_disable(newpcb);

    printf("TCP client connected\n");
    return ERR_OK;
}

bool tcp_server_start(uint16_t port) {
    struct tcp_pcb *pcb = tcp_new_ip_type(IPADDR_TYPE_ANY);
    if (!pcb) return false;

    if (tcp_bind(pcb, IP_ANY_TYPE, port) != ERR_OK) {
        tcp_close(pcb);
        return false;
    }

    /* Listen with a backlog of 1 — see single-client policy above. */
    server_pcb = tcp_listen_with_backlog(pcb, 1);
    if (!server_pcb) {
        tcp_close(pcb);
        return false;
    }

    tcp_accept(server_pcb, on_accept);
    return true;
}

bool tcp_server_send_line(const char *line) {
    if (client_pcb == NULL) return false;

    u16_t len = (u16_t)strlen(line);
    if (tcp_sndbuf(client_pcb) < len) {
        /* Send buffer full — drop this sample rather than block. The next
         * 2 s tick will produce a fresh reading anyway. */
        return false;
    }

    /* TCP_WRITE_FLAG_COPY: lwIP copies the bytes, so `line` may be a stack
     * buffer that goes out of scope immediately after this call returns. */
    err_t e = tcp_write(client_pcb, line, len, TCP_WRITE_FLAG_COPY);
    if (e != ERR_OK) return false;

    /* Force the segment out now instead of waiting for the next coalesce. */
    tcp_output(client_pcb);
    return true;
}

bool tcp_server_has_client(void) {
    return client_pcb != NULL;
}
