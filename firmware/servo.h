#ifndef SERVO_H
#define SERVO_H

#include "pico/stdlib.h"

/* Configure the given GPIO for 50 Hz PWM suitable for an SG90 hobby servo. */
void servo_init(uint gpio_pin);

/* Command the servo to a position in degrees. Values are clamped to [0, 180]. */
void servo_set_angle(uint angle_deg);

#endif /* SERVO_H */
