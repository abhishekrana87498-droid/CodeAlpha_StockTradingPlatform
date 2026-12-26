package com.codealpha.stocktrading.view;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Green confirmation banner that slides open, stays for a few seconds and slides closed again. */
public class Toast extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int FULL_HEIGHT = 48;

    private final JLabel label = new JLabel();
    private double openness;
    private transient Timer slide;
    private final transient Timer hideLater = new Timer(4500, e -> close());

    public Toast() {
        super(new BorderLayout(12, 0));
        setOpaque(false);
        setBorder(new EmptyBorder(0, 18, 0, 6));
        label.setForeground(new Color(0xA7F3D0));
        JButton close = new JButton("\u00D7");
        close.setFocusable(false);
        close.setBorderPainted(false);
        close.setContentAreaFilled(false);
        close.setForeground(new Color(0xA7F3D0));
        close.setToolTipText("Dismiss");
        close.getAccessibleContext().setAccessibleName("Dismiss message");
        close.addActionListener(e -> close());
        add(label, BorderLayout.CENTER);
        add(close, BorderLayout.EAST);
        hideLater.setRepeats(false);
        setVisible(false);
    }

    /** Shows {@code message} and hides it again after a few seconds. */
    public void show(String message) {
        label.setText(message);
        setVisible(true);
        hideLater.restart();
        animateTo(1.0);
    }

    private void close() {
        hideLater.stop();
        animateTo(0.0);
    }

    private void animateTo(double target) {
        if (slide != null) {
            slide.stop();
        }
        double from = openness;
        if (Animator.disabled()) {
            openness = target;
            applyOpenness();
            return;
        }
        slide = Animator.run(220, t -> {
            openness = from + (target - from) * t;
            applyOpenness();
        }, null);
    }

    private void applyOpenness() {
        setVisible(openness > 0.01);
        invalidate();
        java.awt.Container parent = getParent();
        if (parent != null) {
            parent.revalidate();
            parent.repaint();
        }
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(super.getPreferredSize().width, (int) Math.round(FULL_HEIGHT * openness));
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int alpha = (int) Math.round(255 * Math.min(1.0, openness * 1.5));
            g2.setColor(new Color(0x12, 0x37, 0x2E, alpha));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            g2.setColor(new Color(0x1F, 0x6B, 0x55, alpha));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
