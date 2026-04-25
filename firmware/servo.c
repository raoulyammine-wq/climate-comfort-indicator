#include "servo.h"
#include "hardware/pwm.h"
#include "hardware/clocks.h"
#include "hardware/gpio.h"


static uint SERVO_PIN = 14;
static uint slice_num = 0;

void servo_init(uint gpio_pin) {
    SERVO_PIN = gpio_pin;

    gpio_set_function(SERVO_PIN, GPIO_FUNC_PWM);
    slice_num = pwm_gpio_to_slice_num(SERVO_PIN);

    /* Force 64 divider and wrap at 39062 for ~50Hz on RP2350 150MHz clock */
    pwm_config config = pwm_get_default_config();
    pwm_config_set_clkdiv(&config, 64.0f);
    pwm_config_set_wrap(&config, 39062);
    pwm_init(slice_num, &config, true);

    servo_set_angle(90);
}

void servo_set_angle(uint angle_deg) {
    if (angle_deg > 180) angle_deg = 180;
    /* Remap pulse for new wrap value
     * 0°=1172, 90°=2929, 180°=4687 */
    uint32_t pulse = 1172 + (angle_deg * 3515) / 180;
    pwm_set_gpio_level(SERVO_PIN, (uint16_t)pulse);
}
