package com.climatecomfort;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class PicoClient {

    // connection states
    public enum State { DISCONNECTED, CONNECTING, CONNECTED }

    private static final int CONNECT_TIMEOUT_MS = 5_000; // max wait to connect
    private static final int INITIAL_BACKOFF_MS = 1_000; // retry delay
    private static final int MAX_BACKOFF_MS     = 10_000;

    // callbacks to GUI
    private final Consumer<SensorData>   onData;
    private final Consumer<State>        onState;
    private final Consumer<String>       onLog;

    // runs networking in background thread
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "pico-client-io");
        t.setDaemon(true); // stops when app closes
        return t;
    });

    private volatile boolean running = false;
    private volatile Socket  socket;

    private String host;
    private int    port;

    public PicoClient(Consumer<SensorData> onData,
                      Consumer<State>      onState,
                      Consumer<String>     onLog) {
        this.onData  = onData;
        this.onState = onState;
        this.onLog   = onLog;
    }

    // start connection
    public synchronized void connect(String host, int port) {
        if (running) disconnect(); // restart if already running
        this.host = host;
        this.port = port;
        this.running = true;
        io.submit(this::runLoop); // run in background
    }

    // stop connection
    public synchronized void disconnect() {
        running = false;
        closeSocketQuietly();
        onState.accept(State.DISCONNECTED);
    }

    // fully stop thread
    public void shutdown() {
        disconnect();
        io.shutdownNow();
    }

    // safely close socket
    private void closeSocketQuietly() {
        Socket s = socket;
        socket = null;
        if (s != null) {
            try { s.close(); } catch (Exception ignored) {}
        }
    }

    // main loop: connect → read → reconnect
    private void runLoop() {
        int backoffMs = INITIAL_BACKOFF_MS;

        while (running) {
            try {
                onState.accept(State.CONNECTING);
                onLog.accept("Connecting to " + host + ":" + port);

                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
                s.setTcpNoDelay(true); // faster updates
                socket = s;

                onState.accept(State.CONNECTED);
                onLog.accept("Connected.");
                backoffMs = INITIAL_BACKOFF_MS;

                // read data from Pico
                try (BufferedReader in = new BufferedReader(
                        new InputStreamReader(s.getInputStream(), StandardCharsets.US_ASCII))) {

                    String line;
                    while (running && (line = in.readLine()) != null) {
                        try {
                            onData.accept(SensorData.parse(line)); // send to GUI
                        } catch (Exception parseErr) {
                            onLog.accept("Bad line: " + line);
                        }
                    }
                }

            } catch (Exception e) {
                onLog.accept("Socket error: " + e.getMessage());
            } finally {
                closeSocketQuietly();
                if (running) onState.accept(State.DISCONNECTED);
            }

            // wait before reconnecting
            if (running) {
                onLog.accept("Reconnecting in " + backoffMs + " ms");
                try {
                    Thread.sleep(backoffMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
                backoffMs = Math.min(backoffMs * 2, MAX_BACKOFF_MS);
            }
        }
    }
}