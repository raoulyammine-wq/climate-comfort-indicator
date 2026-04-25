#include "dht11.h"
#include "hardware/gpio.h"

/* ---------------------------------------------------------------------------
 * DHT11 driver — bit-banged 1-wire protocol.
 *
 * The DHT11 uses a proprietary single-wire protocol. Each read is ~25 ms and
 * transfers exactly 40 bits:
 *     byte0 = integer humidity        (%)
 *     byte1 = decimal humidity        (always 0 on DHT11)
 *     byte2 = integer temperature     (°C)
 *     byte3 = decimal temperature     (always 0 on DHT11)
 *     byte4 = checksum = (b0+b1+b2+b3) & 0xFF
 *
 * Handshake:
 *   1. Host pulls the line low for >= 18 ms, then releases.
 *   2. Sensor pulls low for ~80 µs, then high for ~80 µs.
 *   3. For each of 40 bits: sensor pulls low ~50 µs, then high.
 *      A high pulse of ~26-28 µs means "0", ~70 µs means "1".
 * -------------------------------------------------------------------------*/

static uint DHT_PIN = 15;

void dht11_init(uint gpio_pin) {
    DHT_PIN = gpio_pin;
    gpio_init(DHT_PIN);
    gpio_set_dir(DHT_PIN, GPIO_IN);
    gpio_pull_up(DHT_PIN);  /* idle state is logic high */
}

/* Wait until the pin reaches `level`, or until `timeout_us` elapses.
 * Returns the number of µs we spent waiting, or -1 on timeout. */
static int32_t wait_for_level(bool level, uint32_t timeout_us) {
    absolute_time_t start = get_absolute_time();
    while (gpio_get(DHT_PIN) != level) {
        if ((uint32_t)absolute_time_diff_us(start, get_absolute_time()) > timeout_us) {
            return -1;
        }
    }
    return (int32_t)absolute_time_diff_us(start, get_absolute_time());
}

bool dht11_read(dht11_reading_t *out) {
    uint8_t data[5] = {0};

    /* 1. Host start signal: drive low for >= 18 ms. */
    gpio_set_dir(DHT_PIN, GPIO_OUT);
    gpio_put(DHT_PIN, 0);
    sleep_ms(20);

    /* 2. Release the bus. Pull-up returns it to high; sensor will pull low. */
    gpio_put(DHT_PIN, 1);
    sleep_us(30);
    gpio_set_dir(DHT_PIN, GPIO_IN);
    gpio_pull_up(DHT_PIN);

    /* 3. Sensor response: ~80 µs low, then ~80 µs high, then first bit. */
    if (wait_for_level(false, 200) < 0) return false;
    if (wait_for_level(true,  200) < 0) return false;
    if (wait_for_level(false, 200) < 0) return false;

    /* 4. Shift 40 bits in, MSB first. */
    for (int i = 0; i < 40; i++) {
        /* Each bit begins with ~50 µs low, followed by a variable-length high. */
        if (wait_for_level(true, 100) < 0) return false;
        int32_t high_us = wait_for_level(false, 150);
        if (high_us < 0) return false;

        data[i / 8] <<= 1;
        /* 40 µs threshold cleanly separates "short high" (0) from "long high" (1). */
        if (high_us > 40) {
            data[i / 8] |= 1;
        }
    }

    /* 5. Verify checksum. */
    uint8_t checksum = (uint8_t)(data[0] + data[1] + data[2] + data[3]);
    if (checksum != data[4]) return false;

    /* 6. Decode. DHT11 decimal bytes are typically zero, but we still include
     *    them to stay compatible with DHT22 drop-in replacements. */
    out->humidity_pct  = (float)data[0] + (float)data[1] * 0.1f;
    out->temperature_c = (float)data[2] + (float)data[3] * 0.1f;
    return true;
}
