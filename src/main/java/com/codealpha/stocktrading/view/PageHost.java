package com.codealpha.stocktrading.view;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.CardLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Holds all pages in a CardLayout. When another page is shown, a picture of the old page is faded
 * out on top of the new one, which gives a soft cross-fade instead of a hard jump.
 */
public class PageHost extends JPanel {

    private static final long serialVersionUID = 1L;

    private final CardLayout layout = new CardLayout();
    private transient BufferedImage fadeImage;
    private float fadeAlpha;
    private double slide;   // 1 at the start of a page change, 0 at the end
    private final transient java.util.Map<String, java.awt.Component> pages = new java.util.HashMap<>();
    private transient Timer fadeTimer;
    private String current;

    public PageHost() {
        setOpaque(false);
        setLayout(layout);
    }

    public void addPage(String name, java.awt.Component page) {
        add(page, name);
        pages.put(name, page);
        if (current == null) {
            current = name;
        }
    }

    public String getCurrent() {
        return current;
    }

    public void show(String name) {
        if (name.equals(current)) {
            return;
        }
        if (fadeTimer != null) {
            fadeTimer.stop();
        }
        fadeImage = null;
        if (!Animator.disabled() && isShowing() && getWidth() > 0 && getHeight() > 0) {
            BufferedImage image = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = image.createGraphics();
            try {
                paintChildren(g2);
            } finally {
                g2.dispose();
            }
            fadeImage = image;
        }
        layout.show(this, name);
        current = name;
        if (fadeImage != null) {
            fadeAlpha = 1f;
            slide = 1;
            fadeTimer = Animator.run(320, t -> {
                fadeAlpha = (float) (1 - t);
                slide = 1 - t;
                repaint();
            }, () -> {
                fadeImage = null;
                slide = 0;
                repaint();
            });
        }
        playEntrance(pages.get(name));
    }

    /** Plays the staggered entrance of all Reveal blocks of a page. */
    private void playEntrance(java.awt.Component page) {
        if (!(page instanceof java.awt.Container container)) {
            return;
        }
        List<Reveal> reveals = new ArrayList<>();
        if (page instanceof Reveal r) {
            reveals.add(r);
        } else {
            Reveal.collect(container, reveals);
        }
        int delay = 60;
        for (Reveal reveal : reveals) {
            reveal.play(delay);
            delay += 70;
        }
    }

    @Override
    protected void paintChildren(Graphics g) {
        if (fadeImage != null && slide > 0) {
            // the new page slides in from the right while the old one slides out to the left
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.translate(slide * 44, 0);
                super.paintChildren(g2);
            } finally {
                g2.dispose();
            }
        } else {
            super.paintChildren(g);
        }
        if (fadeImage != null && fadeAlpha > 0f) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.translate(-(1 - slide) * 44, 0);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fadeAlpha));
                g2.drawImage(fadeImage, 0, 0, null);
            } finally {
                g2.dispose();
            }
        }
    }
}
