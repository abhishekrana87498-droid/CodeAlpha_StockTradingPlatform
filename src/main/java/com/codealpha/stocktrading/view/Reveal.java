package com.codealpha.stocktrading.view;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;

/**
 * Wraps one component and lets it "arrive" with a short animation: it fades in while sliding up
 * a few pixels. {@link PageHost} plays every Reveal of a page one after another (a staggered
 * entrance) each time the page is opened.
 */
public class Reveal extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int RISE_PIXELS = 26;

    private double progress = 1.0;
    private transient Timer delayTimer;
    private transient Timer runTimer;

    public Reveal(Component content) {
        super(new BorderLayout());
        setOpaque(false);
        add(content, BorderLayout.CENTER);
    }

    /** Starts the entrance after {@code delayMillis}; until then the content is invisible. */
    public void play(int delayMillis) {
        stop();
        if (Animator.disabled()) {
            progress = 1.0;
            return;
        }
        progress = 0.0;
        repaint();
        delayTimer = new Timer(Math.max(1, delayMillis), e -> {
            runTimer = Animator.run(420, t -> {
                progress = t;
                repaint();
            }, () -> {
                progress = 1.0;
                repaint();
            });
        });
        delayTimer.setRepeats(false);
        delayTimer.start();
    }

    private void stop() {
        if (delayTimer != null) {
            delayTimer.stop();
        }
        if (runTimer != null) {
            runTimer.stop();
        }
    }

    /** Finds all Reveals inside a component (not looking inside another Reveal), in paint order. */
    static void collect(Container root, List<Reveal> out) {
        for (Component child : root.getComponents()) {
            if (child instanceof Reveal reveal) {
                out.add(reveal);
            } else if (child instanceof Container container) {
                collect(container, out);
            }
        }
    }

    @Override
    protected void paintChildren(Graphics g) {
        if (progress >= 1.0) {
            super.paintChildren(g);
            return;
        }
        if (progress <= 0.0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.translate(0, (1 - progress) * RISE_PIXELS);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) progress));
            super.paintChildren(g2);
        } finally {
            g2.dispose();
        }
    }
}
