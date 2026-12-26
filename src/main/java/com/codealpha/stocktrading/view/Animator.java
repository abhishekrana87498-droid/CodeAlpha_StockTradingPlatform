package com.codealpha.stocktrading.view;

import javax.swing.Timer;
import java.util.function.DoubleConsumer;

/** Tiny helper for time based animations (about 60 frames per second, smooth ease-out). */
final class Animator {

    private Animator() {
    }

    /**
     * Calls {@code frame} with a value that moves from 0 to 1 over {@code millis} milliseconds.
     * Must be called on the Swing event thread. Call {@link Timer#stop()} on the result to cancel.
     */
    static Timer run(int millis, DoubleConsumer frame, Runnable done) {
        long start = System.nanoTime();
        Timer timer = new Timer(16, null);
        timer.addActionListener(e -> {
            double t = Math.min(1.0, (System.nanoTime() - start) / (millis * 1_000_000.0));
            frame.accept(easeOut(t));
            if (t >= 1.0) {
                timer.stop();
                if (done != null) {
                    done.run();
                }
            }
        });
        timer.setInitialDelay(0);
        timer.start();
        return timer;
    }

    /** Fast start, soft landing. */
    static double easeOut(double t) {
        double inv = 1 - t;
        return 1 - inv * inv * inv;
    }

    /** True when animations should be skipped (for example in automated screenshots). */
    static boolean disabled() {
        return Boolean.getBoolean("trading.noanim");
    }
}
