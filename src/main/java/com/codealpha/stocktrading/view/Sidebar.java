package com.codealpha.stocktrading.view;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Left navigation bar: logo, page buttons, live-market indicator and the simulation disclaimer. */
public class Sidebar extends JPanel {

    private static final long serialVersionUID = 1L;
    static final int WIDTH = 224;

    private final transient Map<String, NavButton> buttons = new LinkedHashMap<>();
    private final transient ButtonGroup group = new ButtonGroup();
    private final LiveIndicator live = new LiveIndicator();

    public Sidebar(Consumer<String> onSelect) {
        setOpaque(false);
        setLayout(null);
        setPreferredSize(new Dimension(WIDTH, 100));
        setBorder(BorderFactory.createEmptyBorder());

        String[][] pages = {
                {MainFrame.PAGE_DASHBOARD, "Dashboard"}, {MainFrame.TAB_MARKET, "Market"},
                {MainFrame.TAB_PORTFOLIO, "Portfolio"}, {MainFrame.TAB_WATCHLIST, "Watchlist"},
                {MainFrame.TAB_HISTORY, "History"}};
        for (int i = 0; i < pages.length; i++) {
            NavButton button = new NavButton(pages[i][1], i);
            String key = pages[i][0];
            button.addActionListener(e -> onSelect.accept(key));
            group.add(button);
            buttons.put(key, button);
            add(button);
        }
        add(live);
    }

    public void select(String page) {
        NavButton button = buttons.get(page);
        if (button != null) {
            button.setSelected(true);
        }
    }

    public void setLive(boolean running) {
        live.setLive(running);
    }

    @Override
    public void doLayout() {
        int y = 104;
        for (NavButton button : buttons.values()) {
            button.setBounds(12, y, getWidth() - 24, 44);
            y += 50;
        }
        live.setBounds(12, getHeight() - 118, getWidth() - 24, 62);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Theme.sidebar());
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(Theme.border());
            g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());

            // logo tile + name
            g2.setColor(Theme.INDIGO);
            g2.fill(new RoundRectangle2D.Double(20, 26, 40, 40, 12, 12));
            g2.setColor(new Color(0x0A0F1E));
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D trend = new Path2D.Double();
            trend.moveTo(29, 52);
            trend.lineTo(36, 44);
            trend.lineTo(41, 49);
            trend.lineTo(51, 38);
            g2.draw(trend);

            Font base = getFont();
            g2.setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 5f));
            g2.setColor(Theme.textPrimary());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString("Trade", 70, 44);
            g2.setColor(Theme.INDIGO);
            g2.drawString("Sim", 70 + fm.stringWidth("Trade"), 44);
            g2.setFont(base.deriveFont(base.getSize2D() - 1f));
            g2.setColor(Theme.textSecondary());
            g2.drawString("Virtual trading desk", 70, 61);

            g2.setFont(base.deriveFont(Font.BOLD, base.getSize2D() - 2f));
            g2.setColor(Theme.textSecondary());
            g2.drawString("WORKSPACE", 26, 94);

            // disclaimer
            g2.setFont(base.deriveFont(base.getSize2D() - 2f));
            g2.drawString("Simulated prices. Not real", 24, getHeight() - 36);
            g2.drawString("market data or advice.", 24, getHeight() - 22);
        } finally {
            g2.dispose();
        }
    }

    // --------------------------------------------------------------- nav button

    /** Rounded toggle button with a small icon painted by Java2D. */
    private static final class NavButton extends JToggleButton {
        private static final long serialVersionUID = 1L;
        private final int icon;
        private boolean hover;

        NavButton(String text, int icon) {
            super(text);
            this.icon = icon;
            setFocusable(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setHorizontalAlignment(LEFT);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                Color fg;
                if (isSelected()) {
                    g2.setColor(Theme.navSelected());
                    g2.fillRoundRect(0, 0, w, h, 12, 12);
                    g2.setColor(Theme.INDIGO);
                    g2.fillRoundRect(0, 11, 4, h - 22, 4, 4);
                    fg = Theme.navSelectedText();
                } else {
                    if (hover) {
                        g2.setColor(withAlpha(Theme.navSelected(), 120));
                        g2.fillRoundRect(0, 0, w, h, 12, 12);
                    }
                    fg = Theme.textSecondary();
                }
                g2.setColor(fg);
                paintIcon(g2, 16, h / 2 - 9);

                g2.setFont(getFont().deriveFont(Font.BOLD));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(getText(), 46, (h - fm.getHeight()) / 2 + fm.getAscent());
            } finally {
                g2.dispose();
            }
        }

        private void paintIcon(Graphics2D g2, int x, int y) {
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (icon) {
                case 0 -> { // dashboard: four tiles
                    g2.drawRoundRect(x, y, 7, 7, 2, 2);
                    g2.drawRoundRect(x + 11, y, 7, 7, 2, 2);
                    g2.drawRoundRect(x, y + 11, 7, 7, 2, 2);
                    g2.drawRoundRect(x + 11, y + 11, 7, 7, 2, 2);
                }
                case 1 -> { // market: axes + trend
                    g2.drawLine(x, y, x, y + 18);
                    g2.drawLine(x, y + 18, x + 18, y + 18);
                    Path2D p = new Path2D.Double();
                    p.moveTo(x + 4, y + 13);
                    p.lineTo(x + 8, y + 8);
                    p.lineTo(x + 11, y + 11);
                    p.lineTo(x + 17, y + 3);
                    g2.draw(p);
                }
                case 2 -> { // portfolio: briefcase
                    g2.drawRoundRect(x, y + 5, 18, 13, 3, 3);
                    g2.drawRoundRect(x + 5, y, 8, 5, 2, 2);
                }
                case 3 -> { // watchlist: star
                    g2.draw(star(x + 9, y + 9.5, 9.5, 4.2));
                }
                default -> { // history: clock
                    g2.drawOval(x, y, 18, 18);
                    g2.drawLine(x + 9, y + 5, x + 9, y + 9);
                    g2.drawLine(x + 9, y + 9, x + 12, y + 11);
                }
            }
        }
    }

    /** A five-pointed star centred on (cx, cy). */
    static Path2D star(double cx, double cy, double outer, double inner) {
        Path2D path = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double radius = i % 2 == 0 ? outer : inner;
            double angle = -Math.PI / 2 + i * Math.PI / 5;
            double px = cx + Math.cos(angle) * radius;
            double py = cy + Math.sin(angle) * radius;
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        path.closePath();
        return path;
    }

    private static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    // ------------------------------------------------------------ live indicator

    /** "Market is live" card with a softly pulsing dot. */
    private static final class LiveIndicator extends JComponent {
        private static final long serialVersionUID = 1L;
        private boolean live = true;
        private double phase;
        private final transient Timer pulse = new Timer(50, e -> {
            phase += 0.18;
            repaint();
        });

        LiveIndicator() {
            if (!Animator.disabled()) {
                pulse.start();
            }
        }

        void setLive(boolean running) {
            this.live = running;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(Theme.surface());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(Theme.border());
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);

                Color dot = live ? Theme.gain() : Theme.AMBER;
                double glow = live ? 0.5 + 0.5 * Math.sin(phase) : 0;
                g2.setColor(new Color(dot.getRed(), dot.getGreen(), dot.getBlue(), (int) (70 * glow)));
                g2.fillOval(11, 17, 18, 18);
                g2.setColor(dot);
                g2.fillOval(16, 22, 8, 8);

                g2.setFont(getFont().deriveFont(Font.BOLD));
                g2.setColor(Theme.textPrimary());
                g2.drawString(live ? "Market is live" : "Market paused", 38, 31);
                g2.setFont(getFont().deriveFont(getFont().getSize2D() - 1f));
                g2.setColor(Theme.textSecondary());
                g2.drawString(live ? "Prices update every 2 s" : "Press Resume to continue", 16, 50);
            } finally {
                g2.dispose();
            }
        }
    }
}
