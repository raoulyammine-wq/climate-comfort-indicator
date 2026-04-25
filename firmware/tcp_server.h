#ifndef TCP_SERVER_H
#define TCP_SERVER_H

#include <stdbool.h>
#include <stdint.h>

/* Start the lwIP TCP listener on the given port. Returns true on success. */
bool tcp_server_start(uint16_t port);

/* Send a line to the currently-connected client.
 * Returns false if no client is connected or the send failed. */
bool tcp_server_send_line(const char *line);

/* True if exactly one client is currently connected. */
bool tcp_server_has_client(void);

#endif /* TCP_SERVER_H */
