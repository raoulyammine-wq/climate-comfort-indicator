package com.climatecomfort;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Main window for the Climate Comfort Indicator.
 */
public class ClimateComfortFrame extends JFrame {

    /* --- Connection controls --- */
    private final JTextField ipField    = new JTextField("192.168.1.50", 12); // input for IP
    private final JTextField portField  = new JTextField("4242", 5);          // input for port
    private final JButton    connectBtn = new JButton("Connect");             // connect button

    /* --- Live readings --- */
    private final JLabel tempLabel = new JLabel("-- °C", SwingConstants.CENTER); // temperature display
    private final JLabel humLabel  = new JLabel("-- %",  SwingConstants.CENTER); // humidity display

    /* --- Gauge + status --- */
    private final GaugePanel gauge       = new GaugePanel(); // custom gauge
    private final JLabel     statusLabel = new JLabel("Disconnected"); // connection status

    private final PicoClient client; // handles socket connection

    public ClimateComfortFrame() {
        super("Climate Comfort Indicator");

        // create client and connect callbacks
        client = new PicoClient(this::onData, this::onState, this::onLog);

        buildUi(); // build interface

        connectBtn.addActionListener(e -> toggleConnect()); // button click action

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack(); // fit components
        setLocationRelativeTo(null); // center window

        // make sure client stops when window closes
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { client.shutdown(); }
        });
    }

    /* --------------------------- UI construction --------------------------- */

    private void buildUi() {
        setLayout(new BorderLayout(8, 8)); // main layout

        /* top bar (IP + port + button) */
        JPanel north = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        north.add(new JLabel("Pico IP:"));
        north.add(ipField);
        north.add(new JLabel("Port:"));
        north.add(portField);
        north.add(connectBtn);
        add(north, BorderLayout.NORTH);

        /* centre area (gauge + readings) */
        JPanel centre = new JPanel(new BorderLayout());
        centre.add(gauge, BorderLayout.CENTER);

        Font big = tempLabel.getFont().deriveFont(Font.BOLD, 22f); // bigger font
        tempLabel.setFont(big);
        humLabel.setFont(big);

        JPanel readings = new JPanel(new GridLayout(1, 2, 10, 0));
        readings.setBorder(BorderFactory.createEmptyBorder(4, 16, 8, 16));
        readings.add(labeled("Temperature", tempLabel));
        readings.add(labeled("Humidity",    humLabel));
        centre.add(readings, BorderLayout.SOUTH);

        add(centre, BorderLayout.CENTER);

        /* bottom status bar */
        statusLabel.setOpaque(true);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        statusLabel.setBackground(new Color(230, 230, 230));
        add(statusLabel, BorderLayout.SOUTH);
    }

    // helper to create labeled sections
    private JPanel labeled(String title, JComponent body) {
        JPanel p = new JPanel(new BorderLayout());
        JLabel l = new JLabel(title, SwingConstants.CENTER);
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 12f));
        p.add(l,    BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    /* --------------------------- Button handler --------------------------- */

    private void toggleConnect() {
        if ("Connect".equals(connectBtn.getText())) {

            int port;
            try {
                port = Integer.parseInt(portField.getText().trim()); // read port
            } catch (NumberFormatException nfe) {
                // show error if port is invalid
                JOptionPane.showMessageDialog(this,
                        "Port must be a number between 1 and 65535.",
                        "Invalid input", JOptionPane.ERROR_MESSAGE);
                return;
            }

            client.connect(ipField.getText().trim(), port); // connect
            connectBtn.setText("Disconnect");

        } else {
            client.disconnect(); // disconnect
            connectBtn.setText("Connect");
        }
    }

    /* ----------------- PicoClient callbacks -------------------- */

    private void onData(SensorData d) {
        // update UI safely on Swing thread
        SwingUtilities.invokeLater(() -> {
            tempLabel.setText(String.format("%.1f °C", d.temperatureC()));
            humLabel.setText(String.format("%.1f %%", d.humidityPct()));
            gauge.setAngle(d.angleDeg()); // move needle
        });
    }

    private void onState(PicoClient.State s) {
        SwingUtilities.invokeLater(() -> {
            switch (s) {
                case DISCONNECTED -> {
                    statusLabel.setText("Disconnected");
                    statusLabel.setBackground(new Color(240, 210, 210));
                }
                case CONNECTING -> {
                    statusLabel.setText("Connecting…");
                    statusLabel.setBackground(new Color(240, 230, 190));
                }
                case CONNECTED -> {
                    statusLabel.setText("Connected");
                    statusLabel.setBackground(new Color(210, 240, 210));
                }
            }
        });
    }

    private void onLog(String msg) {
        // print logs in console
        System.out.println("[client] " + msg);
    }
}