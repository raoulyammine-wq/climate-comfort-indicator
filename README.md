# Climate Comfort Indicator

Wireless temperature/humidity dashboard built around a **Raspberry Pi Pico 2 W**
(RP2350 + WiFi), a **DHT11** sensor and an **SG90** servo. The Pico runs as a
TCP server on your local WiFi, and a Java Swing client connects, receives
readings, and mirrors the physical needle in an arc gauge.

```
   DHT11 ── GPIO 15 ┐
                    │     ┌──── WiFi (TCP/IP, port 4242) ────┐
                    ├──> Pico 2 W ────────────────────────────┼──> Java Swing GUI
                    │                                         │       (live gauge,
   SG90  ── GPIO 14 ┘                                         │        temp + humidity)
                                                              ▼
                                                    Reads "TEMP:23.5,HUM:60.2,ANGLE:90"
```

---

## Repository layout

```
climate-comfort-indicator/
├── firmware/                 # Pico 2 W C sources + CMakeLists.txt
│   ├── CMakeLists.txt
│   ├── pico_sdk_import.cmake
│   ├── wifi_config.h         # ← edit your SSID/PASSWORD here
│   ├── main.c                # 2 s sample loop + WiFi bring-up
│   ├── dht11.{h,c}           # bit-banged DHT11 driver
│   ├── servo.{h,c}           # 50 Hz PWM driver for SG90
│   └── tcp_server.{h,c}      # lwIP raw-API TCP server on port 4242
│
├── java-app/
│   └── src/com/climatecomfort/
│       ├── Main.java                  # entry point
│       ├── ClimateComfortFrame.java   # JFrame layout + wiring
│       ├── GaugePanel.java            # custom-painted arc gauge
│       ├── PicoClient.java            # ExecutorService + auto-reconnect
│       └── SensorData.java            # parser + value object
│
├── WIRING.md                 # detailed pin-out
├── REPORT.md                 # protocol justification report
└── README.md                 # this file
```

---

## 1. Wiring

See `WIRING.md` for a diagram. Quick summary:

| Pico 2 W pin | Function          | Connects to         |
| ------------ | ----------------- | ------------------- |
| 3V3 (pin 36) | Power             | DHT11 VCC, SG90 V+ *(see note)* |
| GND (pin 38) | Ground            | DHT11 GND, SG90 GND |
| GPIO 14      | Servo PWM         | SG90 signal (orange / yellow) |
| GPIO 15      | DHT11 data        | DHT11 DATA          |

> **Note on servo power:** an SG90 can briefly draw 600–700 mA when stalling.
> The Pico's 3V3 rail is not rated for that. For reliable operation, power
> the SG90 from a separate 5 V supply (or VBUS / VSYS if powered from a
> capable USB charger) and tie all grounds together. For light-load demo use
> the on-board 3V3 will usually cope.

A 10 kΩ pull-up between the DHT11 DATA line and 3V3 is recommended; the
firmware also enables the Pico's internal pull-up.

---

## 2. Setting your WiFi credentials

Open `firmware/wifi_config.h` and edit the two `#define`s:

```c
#define WIFI_SSID      "YOUR_WIFI_SSID"
#define WIFI_PASSWORD  "YOUR_WIFI_PASSWORD"
#define TCP_PORT       4242
```

The credentials are baked into the firmware image, which is the simplest flow
for a classroom build. **Don't commit them to a public repo.**

---

## 3. Build & flash the firmware

You need the official **Pico SDK** ≥ 2.0 (which adds RP2350 / Pico 2 W support).

### One-time setup

1. Install the toolchain: `arm-none-eabi-gcc`, `cmake`, `ninja-build` (or
   `make`), `git`, `python3`.
2. Clone the SDK and tell CMake where it lives:
   ```bash
   git clone -b master https://github.com/raspberrypi/pico-sdk.git
   cd pico-sdk && git submodule update --init && cd ..
   export PICO_SDK_PATH="$PWD/pico-sdk"
   ```

### Build

From the project root:

```bash
cd firmware
mkdir build && cd build
cmake -G Ninja ..
ninja
```

This produces `climate_comfort.uf2`.

### Flash

1. Hold **BOOTSEL** on the Pico 2 W and plug it into USB. It mounts as a
   USB drive named `RP2350`.
2. Drag `climate_comfort.uf2` onto the drive. The Pico reboots and the
   drive disappears.

### Find the Pico's IP address

The firmware prints its IP over USB CDC. Open a serial terminal at any baud
rate (USB CDC ignores it):

```bash
# Linux / macOS
screen /dev/ttyACM0

# Windows
# Open Device Manager → Ports → COMx, then use PuTTY (Serial, COMx)
```

You should see:

```
=== Climate Comfort Indicator (Pico 2 W) ===
Connecting to WiFi SSID: ...
WiFi connected. IP address: 192.168.1.50
TCP server listening on port 4242
```

If you don't have a serial cable handy, check your router's DHCP client list
for a host whose name starts with `PicoW` or whose MAC begins with `28:CD:C1`.

---

## 4. Build & run the Java app

Requires **JDK 17** or newer (the code uses records and `switch` expressions).

From the project root:

```bash
cd java-app
mkdir -p out
javac -d out $(find src -name '*.java')
java -cp out com.climatecomfort.Main
```

On Windows PowerShell:

```powershell
cd java-app
mkdir out
javac -d out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName })
java -cp out com.climatecomfort.Main
```

In the GUI:

1. Type the Pico's IP into the "Pico IP" field (port stays at 4242).
2. Click **Connect**.
3. Within ~2 seconds the gauge needle, temperature, and humidity should
   update. The status bar turns green.

If the Pico reboots or the WiFi blips, the client backs off and reconnects
automatically (1 s, 2 s, 4 s, 8 s, capped at 10 s). Click **Disconnect** to
stop it cleanly.

---

## 5. Quick sanity check without the Java app

Any of these should print one CSV line every 2 seconds:

```bash
nc 192.168.1.50 4242
# or
curl --tcp-fastopen telnet://192.168.1.50:4242
```

Output:
```
TEMP:23.5,HUM:60.2,ANGLE:90
TEMP:23.5,HUM:60.1,ANGLE:90
...
```

---

## 6. Final report

The protocol-selection write-up (TCP vs UART vs UDP vs MQTT, message format,
latency, reliability) lives in `REPORT.md`.
