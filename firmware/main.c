#include <stdio.h>

#include "pico/stdlib.h"
#include "pico/cyw43_arch.h"
#include "lwip/ip4_addr.h"

#include "wifi_config.h"
#include "dht11.h"
#include "servo.h"
#include "tcp_server.h"



#define DHT_GPIO    15
#define SERVO_GPIO  14
#define SAMPLE_MS   2000

/* Map temperature → physical needle angle.
 *   < 18 °C  → 0°    (Cold)
 *   18..26 °C → 90°  (Comfortable)
 *   > 26 °C  → 180°  (Hot)
 * The arc gauge in the Java GUI uses the same mapping, so the on-screen
 * needle and the physical needle stay in lock-step. */
static uint angle_for_temperature(float t_c) {
    if (t_c < 18.0f) return 0;
    if (t_c > 26.0f) return 180;
    return 90;
}

int main(void) {
    stdio_init_all();
    /* Brief delay so a USB CDC terminal has time to attach before our first
     * printf — useful when watching the WiFi handshake on first boot. */
    sleep_ms(2000);

    printf("\n=== Climate Comfort Indicator (Pico 2 W) ===\n");

    /* ----- 1. Bring up the on-board CYW43 WiFi chip in station mode ----- */
    if (cyw43_arch_init()) {
        printf("ERROR: cyw43_arch_init() failed\n");
        return 1;
    }
    cyw43_arch_enable_sta_mode();

    printf("Connecting to WiFi SSID: %s ...\n", WIFI_SSID);
    if (cyw43_arch_wifi_connect_timeout_ms(WIFI_SSID,
                                       WIFI_PASSWORD,
                                           CYW43_AUTH_WPA2_AES_PSK,
                                           30000)) {
        printf("ERROR: WiFi connect failed/timed out\n");
        return 1;
    }
    printf("WiFi connected. IP address: %s\n",
           ip4addr_ntoa(netif_ip4_addr(netif_default)));

    /* ----- 2. Initialise the on-board peripherals ----- */
    dht11_init(DHT_GPIO);
    servo_init(SERVO_GPIO);

    /* ----- 3. Start the TCP server on the configured port ----- */
    if (!tcp_server_start(TCP_PORT)) {
        printf("ERROR: failed to start TCP server\n");
        return 1;
    }
    printf("TCP server listening on port %d\n", TCP_PORT);
    printf("Waiting for Java client to connect...\n");

    /* ----- 4. Main 2 s sampling + broadcast loop ----- */
    absolute_time_t next_sample = make_timeout_time_ms(SAMPLE_MS);

    while (true) {
        /* In threadsafe-background mode the WiFi driver runs from a timer
         * interrupt, so we do not strictly have to poll. We still call
         * cyw43_arch_poll() once per loop iteration as a no-op safety net
         * that costs nothing on this build. */
        cyw43_arch_poll();

        if (absolute_time_diff_us(get_absolute_time(), next_sample) <= 0) {
            next_sample = make_timeout_time_ms(SAMPLE_MS);

            dht11_reading_t r;
            if (dht11_read(&r)) {
                uint angle = angle_for_temperature(r.temperature_c);
                servo_set_angle(angle);

                /* Format: TEMP:23.5,HUM:60.2,ANGLE:90\n
                 * Newline-terminated so the Java side can use BufferedReader.readLine(). */
                char line[64];
                int n = snprintf(line, sizeof(line),
                                 "TEMP:%.1f,HUM:%.1f,ANGLE:%u\n",
                                 r.temperature_c, r.humidity_pct, angle);
                if (n > 0) {
                    printf("%s", line);  /* USB-CDC mirror for debugging */
                    if (tcp_server_has_client()) {
                        tcp_server_send_line(line);
                    }
                }
            } else {
                printf("DHT11 read failed (timing/checksum)\n");
            }
        }

        /* Sleep until either the next sample is due or there is network work
         * to do, whichever happens first. Saves power and keeps lwIP timers
         * responsive without a busy-wait. */
        cyw43_arch_wait_for_work_until(next_sample);
    }

    /* Unreachable, but keeps the compiler quiet. */
    cyw43_arch_deinit();
    return 0;
}
