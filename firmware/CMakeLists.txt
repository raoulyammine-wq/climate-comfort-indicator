# == DO NOT EDIT THE FOLLOWING LINES for the Raspberry Pi Pico VS Code Extension to work ==
if(WIN32)
    set(USERHOME $ENV{USERPROFILE})
else()
    set(USERHOME $ENV{HOME})
endif()
set(sdkVersion 2.2.0)
set(toolchainVersion 14_2_Rel1)
set(picotoolVersion 2.2.0-a4)
set(picoVscode ${USERHOME}/.pico-sdk/cmake/pico-vscode.cmake)
if (EXISTS ${picoVscode})
    include(${picoVscode})
endif()
# ====================================================================================
cmake_minimum_required(VERSION 3.13)

# ---------------------------------------------------------------------------
# Board selection.
# Pico 2 W has the RP2350 chip + CYW43439 WiFi. The SDK reads PICO_BOARD
# to pick the right linker script, default pins and WiFi driver.
# ---------------------------------------------------------------------------
set(PICO_BOARD pico2_w CACHE STRING "Pico board to build for")

# Pull in the Pico SDK (expects PICO_SDK_PATH env var to point at an SDK clone)
include(pico_sdk_import.cmake)

project(climate_comfort C CXX ASM)
set(CMAKE_C_STANDARD   11)
set(CMAKE_CXX_STANDARD 17)

pico_sdk_init()

# ---------------------------------------------------------------------------
# Firmware executable. Each .c file is a separate module:
#   main.c        — orchestration / 2 s loop
#   dht11.c       — bit-banged DHT11 1-wire protocol
#   servo.c       — 50 Hz PWM driver for the SG90
#   tcp_server.c  — lwIP raw TCP server on port 4242
# ---------------------------------------------------------------------------
add_executable(climate_comfort
    main.c
    dht11.c
    servo.c
    tcp_server.c
)

target_include_directories(climate_comfort PRIVATE
    ${CMAKE_CURRENT_LIST_DIR}
)

# ---------------------------------------------------------------------------
# Libraries.
# pico_cyw43_arch_lwip_threadsafe_background gives us WiFi + lwIP running on
# a timer IRQ — we do NOT have to call a poll function from the main loop
# (though it is still safe to do so).
# ---------------------------------------------------------------------------
target_link_libraries(climate_comfort
    pico_stdlib
    hardware_gpio
    hardware_pwm
    hardware_clocks
    pico_cyw43_arch_lwip_threadsafe_background
)

# Use USB CDC for printf() debugging; leave UART off so GPIO 0/1 are free.
pico_enable_stdio_usb(climate_comfort  1)
pico_enable_stdio_uart(climate_comfort 0)

# Generate the .uf2 you drag onto the Pico in BOOTSEL mode.
pico_add_extra_outputs(climate_comfort)
