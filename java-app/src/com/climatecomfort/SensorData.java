package com.climatecomfort;

/**
 * Stores one sensor reading (temperature, humidity, angle).
 */
public record SensorData(double temperatureC, double humidityPct, int angleDeg) {

    // converts a line of text into SensorData
    public static SensorData parse(String line) {
        double t = 0.0; // temperature
        double h = 0.0; // humidity
        int    a = 0;   // angle

        // split line like: TEMP:23.5,HUM:60.2,ANGLE:90
        for (String part : line.trim().split(",")) {

            String[] kv = part.split(":", 2);
            if (kv.length != 2) continue; // skip bad format

            String key   = kv[0].trim();
            String value = kv[1].trim();

            try {
                switch (key) {
                    case "TEMP"  -> t = Double.parseDouble(value); // read temperature
                    case "HUM"   -> h = Double.parseDouble(value); // read humidity
                    case "ANGLE" -> a = Integer.parseInt(value);   // read angle
                    default      -> { /* ignore anything else */ }
                }
            } catch (NumberFormatException ignored) {
                // if one value is bad, skip it but keep others
            }
        }

        return new SensorData(t, h, a); // create object
    }
}