package com.climatecomfort;

import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.SwingConstants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;

public class GaugePanel extends JPanel {

    // currentAngle = what is shown now
    // targetAngle = where the needle should go
    private double currentAngle = 90.0;
    private double targetAngle  = 90.0;

    // controls how smooth the animation is
    private static final double EASE_FACTOR = 0.15;

    public GaugePanel() {
        setPreferredSize(new Dimension(520, 320)); // size of panel
        setBackground(Color.WHITE); // background color

        // timer runs ~60 times per second to animate needle
        Timer animator = new Timer(16, e -> {
            double delta = targetAngle - currentAngle; // difference to move

            if (Math.abs(delta) < 0.2) { // if very close
                if (currentAngle != targetAngle) {
                    currentAngle = targetAngle; // snap to final position
                    repaint(); // redraw
                }
            } else {
                currentAngle += delta * EASE_FACTOR; // move slowly toward target
                repaint(); // redraw
            }
        });
        animator.start();
    }

    // sets a new angle for the needle (between 0 and 180)
    public void setAngle(int degrees) {
        targetAngle = Math.max(0, Math.min(180, degrees)); // keep in range
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        // smoother graphics
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();  // panel width
        int h = getHeight(); // panel height

        // calculate size and position of gauge
        int diameter = Math.min(w - 40, (h - 60) * 2);
        int radius   = diameter / 2;
        int cx       = w / 2;       // center x
        int cy       = h - 50;      // center y (bottom area)

        drawZones(g2, cx, cy, radius);        // draw colored arcs
        drawZoneLabels(g2, cx, cy, radius);   // draw text labels
        drawTicks(g2, cx, cy, radius);        // draw tick marks
        drawNeedle(g2, cx, cy, radius);       // draw needle

        g2.dispose(); // clean up
    }

    // draws the colored temperature zones
    private void drawZones(Graphics2D g2, int cx, int cy, int r) {
        g2.setStroke(new BasicStroke(24f)); // thickness of arc

        g2.setColor(new Color(70, 130, 220)); // blue (cold)
        g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 120, 60, Arc2D.OPEN));

        g2.setColor(new Color(60, 180, 90)); // green (comfortable)
        g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 60, 60, Arc2D.OPEN));

        g2.setColor(new Color(220, 70, 70)); // red (hot)
        g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 0, 60, Arc2D.OPEN));
    }

    // draws labels for each zone
    private void drawZoneLabels(Graphics2D g2, int cx, int cy, int r) {
        g2.setColor(Color.DARK_GRAY);
        g2.setFont(getFont().deriveFont(Font.BOLD, 13f));

        int outset = r + 22; // distance outside the arc

        drawCenteredText(g2, "Cold",        polarX(cx, outset, 150), polarY(cy, outset, 150));
        drawCenteredText(g2, "Comfortable", polarX(cx, outset,  90), polarY(cy, outset,  90));
        drawCenteredText(g2, "Hot",         polarX(cx, outset,  30), polarY(cy, outset,  30));
    }

    // draws small tick marks (0, 90, 180)
    private void drawTicks(Graphics2D g2, int cx, int cy, int r) {
        g2.setColor(new Color(120, 120, 120));
        g2.setStroke(new BasicStroke(2f));

        for (int input = 0; input <= 180; input += 90) {
            int screenDeg = 180 - input; // flip direction

            int x1 = polarX(cx, r - 14, screenDeg);
            int y1 = polarY(cy, r - 14, screenDeg);
            int x2 = polarX(cx, r + 4,  screenDeg);
            int y2 = polarY(cy, r + 4,  screenDeg);

            g2.drawLine(x1, y1, x2, y2);
        }
    }

    // draws the needle
    private void drawNeedle(Graphics2D g2, int cx, int cy, int r) {
        double screenDeg = 180.0 - currentAngle; // convert angle

        int tipX = polarX(cx, r - 18, screenDeg);
        int tipY = polarY(cy, r - 18, screenDeg);

        g2.setStroke(new BasicStroke(4f));
        g2.setColor(Color.BLACK);

        g2.drawLine(cx, cy, tipX, tipY); // needle line
        g2.fillOval(cx - 9, cy - 9, 18, 18); // center circle
    }

    // converts angle to x coordinate
    private static int polarX(int cx, int radius, double deg) {
        return cx + (int) Math.round(Math.cos(Math.toRadians(deg)) * radius);
    }

    // converts angle to y coordinate
    private static int polarY(int cy, int radius, double deg) {
        return cy - (int) Math.round(Math.sin(Math.toRadians(deg)) * radius);
    }

    // draws text centered at a point
    private static void drawCenteredText(Graphics2D g2, String text, int x, int y) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, x - fm.stringWidth(text) / 2, y + fm.getAscent() / 2);
    }

    // avoids unused warning
    @SuppressWarnings("unused")
    private static final int CENTER = SwingConstants.CENTER;
}