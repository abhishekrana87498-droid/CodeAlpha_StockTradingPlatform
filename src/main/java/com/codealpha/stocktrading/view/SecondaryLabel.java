package com.codealpha.stocktrading.view;

import javax.swing.JLabel;
import javax.swing.UIManager;

/**
 * A label with muted text colour. The colour is re-read in {@link #updateUI()},
 * so it adapts when the user switches between dark and light mode.
 */
public class SecondaryLabel extends JLabel {

    private static final long serialVersionUID = 1L;

    public SecondaryLabel(String text) {
        super(text);
    }

    @Override
    public void updateUI() {
        super.updateUI();
        setForeground(UIManager.getColor("Label.disabledForeground"));
    }
}
