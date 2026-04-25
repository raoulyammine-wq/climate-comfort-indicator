# Wiring

Pin numbers below are **physical pin numbers** on the 40-pin Pico 2 W header.
GPIO numbers are the SDK's logical names (what the firmware actually uses).

## Pin map

| Component        | Wire colour (typical) | Pico 2 W pin   | GPIO    | Notes                          |
| ---------------- | --------------------- | -------------- | ------- | ------------------------------ |
| DHT11 — VCC      | red                   | pin 36 (3V3)   | —       | 3.3 V from on-board regulator  |
| DHT11 — DATA     | yellow / white        | pin 20         | GPIO 15 | 10 kΩ pull-up to 3V3 (datasheet); internal pull-up also enabled |
| DHT11 — GND      | black                 | pin 38 (GND)   | —       | Common ground                  |
| SG90 — V+        | red                   | pin 40 (VBUS) **or** external 5 V | — | 4.8–6 V; see *Servo power* below |
| SG90 — Signal    | orange / yellow       | pin 19         | GPIO 14 | 50 Hz PWM, 0.5–2.5 ms pulse    |
| SG90 — GND       | brown                 | pin 38 (GND)   | —       | Tie to Pico GND **and** the supply ground |

## ASCII sketch

```
                       ┌──────────────────────┐
                       │      Pico 2 W        │
                       │                      │
        DHT11 DATA ────┤ pin 20 / GPIO 15     │
        DHT11 VCC  ────┤ pin 36 (3V3 OUT)     │
        DHT11 GND  ────┤ pin 38 (GND) ────────┼──── SG90 GND
        SG90 SIGNAL ───┤ pin 19 / GPIO 14     │
                       │ pin 40 (VBUS) ───────┼──── SG90 V+ (or use external 5 V)
                       └──────────────────────┘

         DHT11 (front, vents up):
                 ┌───────────┐
                 │ ▓▓▓▓▓▓▓▓▓ │
                 │           │
                 └─┬──┬──┬──┬┘
                   │  │  │  │
                  VCC DATA NC GND       ← 4-pin module variants exist; see your part
                                          (3-pin breakout boards omit the unused pin)
```

## Servo power

The SG90 is rated to draw up to ~250 mA running and 600–700 mA stalling.
The Pico's on-board 3V3 regulator is **not** rated for that:

* **Light demo loads (no end-stop, no torque):** powering the SG90 from VBUS
  (pin 40, ~5 V from USB) typically works.
* **Anything with mechanical load or a real needle:** use a separate 5 V
  supply (battery pack, bench supply, USB power bank). **Tie the supply
  ground to a Pico GND pin** so the PWM signal has a common reference.

## DHT11 timing

The DHT11 datasheet says no faster than one reading per second. The firmware
samples every 2 s, well within spec. The internal Pico pull-up plus the
~10 kΩ external pull-up keeps the data line at a clean idle-high.

## Quick continuity check before powering up

1. Multimeter to continuity-beep mode.
2. Probe `Pico GND` ↔ `DHT11 GND` ↔ `SG90 GND` — all should beep.
3. Probe `Pico GPIO 14` ↔ `SG90 signal` — should beep.
4. Probe `Pico GPIO 15` ↔ `DHT11 DATA` — should beep.
5. Confirm **no continuity** between any 3V3/5V rail and ground.
