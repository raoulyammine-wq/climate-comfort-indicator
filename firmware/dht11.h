#ifndef DHT11_H
#define DHT11_H

#include <stdbool.h>
#include "pico/stdlib.h"

/* A single reading from the DHT11. Temperature in °C, humidity in %RH. */
typedef struct {
    float temperature_c;
    float humidity_pct;
} dht11_reading_t;

/* Configure the GPIO as a DHT11 data line (idle-high via internal pullup). */
void dht11_init(uint gpio_pin);

/* Perform one full read. Returns true on success + valid checksum,
 * false if the sensor did not respond in time or the checksum failed.
 * Must not be called more often than once every ~1 s per the datasheet. */
bool dht11_read(dht11_reading_t *out);

#endif /* DHT11_H */
