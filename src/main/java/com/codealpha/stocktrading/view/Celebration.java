package com.codealpha.stocktrading.view;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Confetti burst that plays after a successful order. It is the window's glass pane, so it is
 * drawn above everything, but it never takes mouse clicks ({@link #contains} is always false).
 */
public class Celebration extends JComponent {

    private static final long serialVersionUID = 1L;
    private static final Color[] BUY_COLORS = {
            new Color(0x34D399), new Color(0x10B981), new Color(0x7C8CFF), new Color(0xFBBF24), new Color(0x38BDF8)};
    private static final Color[] SELL_COLORS = {
            new Color(0xFB7185), new Color(0xF59E0B), new Color(0xA78BFA), new Color(0xFBBF24), new Color(0x38BDF8)};

    private static final class Piece {
        double x;
        double y;
        double vx;
        double vy;
        double angle;
        double spin;
        int w;
        int h;
        Color color;
    }

    private final transient List<Piece> pieces = new ArrayList<>();
    private final transient Random random = new Random();
    private transient Timer timer;
    private long startNanos;

    public Celebration() {
        setOpaque(false);
        setVisible(false);
    }

    /** Bursts confetti from the given point (in this component's coordinates). */
    public void burst(int originX, int originY, boolean buy) {
        if (Animator.disabled()) {
            return;
        }
        Color[] palette = buy ? BUY_COLORS : SELL_COLORS;
        pieces.clear();
        for (int i = 0; i < 90; i++) {
            Piece p = new Piece();
            p.x = originX;
            p.y = originY;
            double direction = -Math.PI / 2 + (random.nextDouble() - 0.5) * Math.PI * 1.1;
            double speed = 5 + random.nextDouble() * 11;
            p.vx = Math.cos(direction) * speed;
            p.vy = Math.sin(direction) * speed;
            p.angle = random.nextDouble() * Math.PI * 2;
            p.spin = (random.nextDouble() - 0.5) * 0.5;
            p.w = 6 + random.nextInt(6);
            p.h = 3 + random.nextInt(4);
            p.color = palette[random.nextInt(palette.length)];
            pieces.add(p);
        }
        startNanos = System.nanoTime();
        setVisible(true);
        if (timer != null) {
            timer.stop();
        }
        timer = new Timer(16, e -> step());
        timer.start();
    }

    private void step() {
        double seconds = (System.nanoTime() - startNanos) / 1e9;
        for (Piece p : pieces) {
            p.vy += 0.38;
            p.vx *= 0.985;
            p.x += p.vx;
            p.y += p.vy;
            p.angle += p.spin;
        }
        if (seconds > 2.0) {
            timer.stop();
            pieces.clear();
            setVisible(false);
        }
        repaint();
    }

    @Override
    public boolean contains(int x, int y) {
        return false;   // clicks go through to the real window
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (pieces.isEmpty()) {
            return;
        }
        double seconds = (System.nanoTime() - startNanos) / 1e9;
        float alpha = (float) Math.max(0, Math.min(1, (2.0 - seconds) / 0.7));
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
            AffineTransform base = g2.getTransform();
            for (Piece p : pieces) {
                g2.setTransform(base);
                g2.translate(p.x, p.y);
                g2.rotate(p.angle);
                g2.setColor(p.color);
                g2.fillRect(-p.w / 2, -p.h / 2, p.w, p.h);
            }
        } finally {
            g2.dispose();
        }
    }
}
