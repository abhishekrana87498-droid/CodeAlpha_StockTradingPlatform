package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.model.Stock;

import java.awt.Color;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Remembers which price just went up or down, so the table can flash that cell green or red and
 * let the colour fade away again.
 */
final class PriceFlash {

    private static final long DURATION_NANOS = 900_000_000L;

    private record Flash(int direction, long startedAt) {
    }

    private final Map<String, BigDecimal> last = new HashMap<>();
    private final Map<String, Flash> flashes = new HashMap<>();

    /** Call after every price update. */
    void record(List<Stock> stocks) {
        long now = System.nanoTime();
        for (Stock stock : stocks) {
            BigDecimal previous = last.put(stock.getSymbol(), stock.getPrice());
            if (previous != null) {
                int direction = stock.getPrice().compareTo(previous);
                if (direction != 0) {
                    flashes.put(stock.getSymbol(), new Flash(direction, now));
                }
            }
        }
    }

    /** True while at least one cell is still fading (the table must keep repainting). */
    boolean active() {
        if (Animator.disabled()) {
            return false;
        }
        long now = System.nanoTime();
        flashes.values().removeIf(f -> now - f.startedAt > DURATION_NANOS);
        return !flashes.isEmpty();
    }

    /** Translucent green or red for the symbol, or {@code null} when it is not flashing. */
    Color overlay(String symbol) {
        Flash flash = flashes.get(symbol);
        if (flash == null || Animator.disabled()) {
            return null;
        }
        double progress = (System.nanoTime() - flash.startedAt) / (double) DURATION_NANOS;
        if (progress >= 1.0) {
            return null;
        }
        int alpha = (int) Math.round(55 * (1 - progress));
        Color base = flash.direction > 0 ? Theme.gain() : Theme.loss();
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), alpha);
    }
}
