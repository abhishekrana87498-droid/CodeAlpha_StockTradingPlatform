package com.codealpha.stocktrading.view;

import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleFunction;

/**
 * Line chart with area fill, grid, axis labels and a hover read-out, painted with plain Java2D
 * (no chart library). Used for the stock price chart and the portfolio performance chart.
 */
public class LineChart extends CardPanel {

    private static final long serialVersionUID = 1L;
    private static final int MAX_GRID_LINES = 4;
    private static final int MIN_GRID_SPACING = 38;

    private String title;
    private String headline = "";
    private Color headlineColor;
    private String emptyMessage = "Collecting data...";
    private String startLabel = "";
    private String endLabel = "";
    private Color fixedColor;
    private transient List<Double> values = List.of();
    private transient DoubleFunction<String> yFormat = v -> String.format(Locale.ROOT, "%.2f", v);
    private int hoverIndex = -1;
    /** 0..1, how much of the line is drawn; animates from 0 to 1 when new data first appears. */
    private double reveal = 1.0;
    private transient Timer revealTimer;

    public LineChart(String title, int preferredHeight) {
        super(new BorderLayout());
        this.title = title;
        setPreferredSize(new Dimension(340, preferredHeight));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                hoverIndex = indexAt(e.getX());
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverIndex = -1;
                repaint();
            }
        };
        addMouseMotionListener(mouse);
        addMouseListener(mouse);
    }

    // ------------------------------------------------------------------- setters

    public void setTitle(String newTitle) {
        if (!java.util.Objects.equals(this.title, newTitle)) {
            replayReveal();
        }
        this.title = newTitle;
        repaint();
    }

    /** Draws the line again from left to right (used when another stock is selected). */
    private void replayReveal() {
        if (Animator.disabled()) {
            return;
        }
        if (revealTimer != null) {
            revealTimer.stop();
        }
        reveal = 0;
        revealTimer = Animator.run(650, t -> {
            reveal = t;
            repaint();
        }, null);
    }

    /** Text shown at the right of the title, for example the latest value. */
    public void setHeadline(String text, Color color) {
        this.headline = text;
        this.headlineColor = color;
        repaint();
    }

    public void setEmptyMessage(String message) {
        this.emptyMessage = message;
        repaint();
    }

    public void setYFormat(DoubleFunction<String> formatter) {
        this.yFormat = formatter;
    }

    /** Fixed line colour; when {@code null} the line is green or red depending on the trend. */
    public void setLineColor(Color color) {
        this.fixedColor = color;
    }

    public void setData(List<Double> newValues, String start, String end) {
        boolean firstData = this.values.size() < 2 && newValues.size() >= 2;
        this.values = List.copyOf(newValues);
        if (firstData) {
            replayReveal();
        }
        this.startLabel = start;
        this.endLabel = end;
        if (hoverIndex >= values.size()) {
            hoverIndex = -1;
        }
        repaint();
    }

    public void clear() {
        this.values = List.of();
        this.headline = "";
        repaint();
    }

    // ------------------------------------------------------------------ geometry

    private Insets plotInsets() {
        FontMetrics fm = getFontMetrics(getFont());
        int axisWidth = fm.stringWidth("\u20B9 99,99,999.99");
        // top = space for the title row, bottom = space for the x-axis labels
        return new Insets(32, axisWidth + 10, 22, 8);
    }

    private int indexAt(int mouseX) {
        if (values.size() < 2) {
            return -1;
        }
        Insets in = getInsets();
        Insets pi = plotInsets();
        int x0 = in.left + pi.left;
        int x1 = getWidth() - in.right - pi.right;
        if (mouseX < x0 || mouseX > x1) {
            return -1;
        }
        double ratio = (mouseX - x0) / (double) (x1 - x0);
        return (int) Math.round(ratio * (values.size() - 1));
    }

    // ------------------------------------------------------------------- painting

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);   // card background
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            Insets in = getInsets();
            int left = in.left;
            int top = in.top;
            int right = getWidth() - in.right;
            int bottom = getHeight() - in.bottom;

            paintHeader(g2, left, top, right);

            if (values.size() < 2) {
                g2.setFont(getFont());
                g2.setColor(Theme.textSecondary());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(emptyMessage, left + (right - left - fm.stringWidth(emptyMessage)) / 2,
                        top + (bottom - top) / 2);
                return;
            }
            paintPlot(g2, left, top, right, bottom);
        } finally {
            g2.dispose();
        }
    }

    private void paintHeader(Graphics2D g2, int left, int top, int right) {
        Font base = getFont();
        g2.setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 1f));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(Theme.textPrimary());
        int maxTitle = (right - left) * 6 / 10;
        g2.drawString(StatCard.ellipsize(title, fm, maxTitle), left, top + fm.getAscent());

        if (!headline.isEmpty()) {
            g2.setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 1f));
            fm = g2.getFontMetrics();
            g2.setColor(headlineColor != null ? headlineColor : Theme.textPrimary());
            String text = StatCard.ellipsize(headline, fm, (right - left) * 4 / 10);
            g2.drawString(text, right - fm.stringWidth(text), top + fm.getAscent());
        }
    }

    private void paintPlot(Graphics2D g2, int left, int top, int right, int bottom) {
        Insets pi = plotInsets();
        int x0 = left + pi.left;
        int x1 = right - pi.right;
        int y0 = top + pi.top;
        int y1 = bottom - pi.bottom;
        if (x1 - x0 < 30 || y1 - y0 < 30) {
            return;
        }

        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (double v : values) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (max - min < 1e-9) {
            double pad = Math.max(Math.abs(max) * 0.005, 0.01);
            min -= pad;
            max += pad;
        } else {
            double pad = (max - min) * 0.08;
            min -= pad;
            max += pad;
        }

        Font base = getFont();
        g2.setFont(base.deriveFont(base.getSize2D() - 1.5f));
        FontMetrics fm = g2.getFontMetrics();

        // grid lines + y labels
        int gridLines = Math.max(2, Math.min(MAX_GRID_LINES, (y1 - y0) / MIN_GRID_SPACING));
        for (int i = 0; i <= gridLines; i++) {
            double value = min + (max - min) * i / gridLines;
            int y = (int) Math.round(y1 - (value - min) / (max - min) * (y1 - y0));
            g2.setColor(Theme.border());
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[]{3f, 4f}, 0f));
            g2.drawLine(x0, y, x1, y);
            g2.setColor(Theme.textSecondary());
            String label = yFormat.apply(value);
            g2.drawString(label, x0 - 6 - fm.stringWidth(label), y + fm.getAscent() / 2 - 1);
        }
        g2.setStroke(new BasicStroke(1f));

        // x labels
        g2.setColor(Theme.textSecondary());
        g2.drawString(startLabel, x0, y1 + fm.getAscent() + 8);
        g2.drawString(endLabel, x1 - fm.stringWidth(endLabel), y1 + fm.getAscent() + 8);

        // line and area
        int n = values.size();
        double[] px = new double[n];
        double[] py = new double[n];
        for (int i = 0; i < n; i++) {
            px[i] = x0 + (x1 - x0) * i / (double) (n - 1);
            py[i] = y1 - (values.get(i) - min) / (max - min) * (y1 - y0);
        }
        Color lineColor = fixedColor != null ? fixedColor
                : (values.get(n - 1) >= values.get(0) ? Theme.gain() : Theme.loss());

        Path2D line = new Path2D.Double();
        line.moveTo(px[0], py[0]);
        for (int i = 1; i < n; i++) {
            line.lineTo(px[i], py[i]);
        }
        Path2D area = new Path2D.Double(line);
        area.lineTo(px[n - 1], y1);
        area.lineTo(px[0], y1);
        area.closePath();

        java.awt.Shape oldClip = g2.getClip();
        if (reveal < 1.0) {
            g2.clipRect(x0 - 4, top - 4, (int) ((x1 - x0 + 8) * reveal), bottom - top + 8);
        }
        g2.setPaint(new GradientPaint(0, y0, withAlpha(lineColor, 70), 0, y1, withAlpha(lineColor, 0)));
        g2.fill(area);
        g2.setPaint(lineColor);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(line);

        // last point marker (appears when the line has been drawn completely)
        if (reveal >= 1.0) {
            g2.fillOval((int) px[n - 1] - 4, (int) py[n - 1] - 4, 8, 8);
        }
        g2.setClip(oldClip);

        // hover read-out
        if (hoverIndex >= 0 && hoverIndex < n) {
            paintHover(g2, px[hoverIndex], py[hoverIndex], values.get(hoverIndex), y0, y1, x0, x1, lineColor);
        }
    }

    private void paintHover(Graphics2D g2, double x, double y, double value, int y0, int y1, int x0, int x1,
                            Color lineColor) {
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(Theme.textSecondary());
        g2.drawLine((int) x, y0, (int) x, y1);
        g2.setColor(lineColor);
        g2.fillOval((int) x - 5, (int) y - 5, 10, 10);
        g2.setColor(Theme.surface());
        g2.fillOval((int) x - 2, (int) y - 2, 4, 4);

        Font base = getFont();
        g2.setFont(base.deriveFont(Font.BOLD, base.getSize2D() - 0.5f));
        FontMetrics fm = g2.getFontMetrics();
        String text = yFormat.apply(value);
        int boxW = fm.stringWidth(text) + 16;
        int boxH = fm.getHeight() + 8;
        int bx = (int) Math.max(x0, Math.min(x1 - boxW, x - boxW / 2.0));
        int by = (int) Math.max(y0, y - boxH - 12);
        g2.setColor(Theme.textPrimary());
        g2.fillRoundRect(bx, by, boxW, boxH, 10, 10);
        g2.setColor(Theme.surface());
        g2.drawString(text, bx + 8, by + 4 + fm.getAscent());
    }

    private static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }
}
