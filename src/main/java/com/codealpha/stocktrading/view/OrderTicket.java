package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.exception.TradingException;
import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.model.TransactionType;
import com.codealpha.stocktrading.util.Money;
import com.codealpha.stocktrading.util.Validator;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Order ticket that sits next to the price chart: Buy / Sell switch, quantity stepper, a live
 * cost estimate and one confirm button. It replaces the old pop-up dialog, so trading never
 * hides the chart.
 */
public class OrderTicket extends CardPanel {

    private static final long serialVersionUID = 1L;

    /** Receives the order; returns {@code null} on success or the error text to show. */
    public interface Handler {
        String submit(TransactionType type, String symbol, String quantityText);
    }

    private final transient Handler handler;
    private transient Stock stock;
    private transient BigDecimal cash = BigDecimal.ZERO;
    private int held;
    private TransactionType type = TransactionType.BUY;

    private final JLabel subtitle = new SecondaryLabel("Select a stock to trade");
    private final JToggleButton buyTab = new JToggleButton("Buy");
    private final JToggleButton sellTab = new JToggleButton("Sell");
    private final JTextField quantity = new JTextField("1", 6);
    private final JLabel priceValue = new JLabel("-");
    private final JLabel totalCaption = new JLabel("Estimated cost");
    private final JLabel totalValue = new JLabel("-");
    private final JLabel cashAfterValue = new JLabel("-");
    private final JLabel heldValue = new JLabel("-");
    private final JLabel error = new JLabel(" ");
    private final JButton confirm = new JButton("Buy");

    public OrderTicket(Handler handler) {
        super(new BorderLayout());
        this.handler = handler;
        setBorder(BorderFactory.createEmptyBorder(10, 16, 12, 16));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Place order");
        title.putClientProperty("FlatLaf.styleClass", "h3");
        title.setFont(title.getFont().deriveFont(Font.BOLD, title.getFont().getSize2D() + 2f));
        left(title);
        left(subtitle);
        content.add(title);
        content.add(subtitle);
        content.add(Box.createVerticalStrut(8));

        // Buy / Sell switch
        ButtonGroup group = new ButtonGroup();
        group.add(buyTab);
        group.add(sellTab);
        buyTab.setFocusable(false);
        sellTab.setFocusable(false);
        buyTab.setSelected(true);
        buyTab.addActionListener(e -> setType(TransactionType.BUY));
        sellTab.addActionListener(e -> setType(TransactionType.SELL));
        JPanel switcher = new JPanel(new GridLayout(1, 2, 6, 0));
        switcher.setOpaque(false);
        switcher.add(buyTab);
        switcher.add(sellTab);
        left(switcher);
        content.add(switcher);
        content.add(Box.createVerticalStrut(10));

        // quantity stepper
        JButton minus = Buttons.secondary("-", e -> step(-1));
        JButton plus = Buttons.secondary("+", e -> step(1));
        JButton max = Buttons.secondary("Max", e -> fillMax());
        minus.getAccessibleContext().setAccessibleName("Decrease quantity");
        plus.getAccessibleContext().setAccessibleName("Increase quantity");
        quantity.setHorizontalAlignment(SwingConstants.CENTER);
        quantity.setFont(quantity.getFont().deriveFont(Font.BOLD, quantity.getFont().getSize2D() + 3f));
        quantity.getAccessibleContext().setAccessibleName("Quantity");
        quantity.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onQuantityEdited();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onQuantityEdited();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onQuantityEdited();
            }
        });
        JPanel qtyRow = new JPanel(new BorderLayout(6, 0));
        qtyRow.setOpaque(false);
        JPanel stepper = new JPanel(new BorderLayout(6, 0));
        stepper.setOpaque(false);
        stepper.add(minus, BorderLayout.WEST);
        stepper.add(quantity, BorderLayout.CENTER);
        stepper.add(plus, BorderLayout.EAST);
        qtyRow.add(new JLabel("Quantity"), BorderLayout.WEST);
        qtyRow.add(stepper, BorderLayout.CENTER);
        qtyRow.add(max, BorderLayout.EAST);
        qtyRow.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        left(qtyRow);
        content.add(qtyRow);
        content.add(Box.createVerticalStrut(8));

        // summary
        content.add(summaryRow(new JLabel("Price per share"), priceValue));
        totalValue.setFont(totalValue.getFont().deriveFont(Font.BOLD, totalValue.getFont().getSize2D() + 2f));
        content.add(summaryRow(totalCaption, totalValue));
        content.add(summaryRow(new JLabel("Cash after order"), cashAfterValue));
        content.add(summaryRow(new JLabel("You hold"), heldValue));
        content.add(Box.createVerticalStrut(4));

        error.setForeground(Theme.loss());
        left(error);
        content.add(error);
        content.add(Box.createVerticalStrut(4));

        confirm.setFocusable(false);
        confirm.setFont(confirm.getFont().deriveFont(Font.BOLD, confirm.getFont().getSize2D() + 1f));
        confirm.addActionListener(e -> submit());
        confirm.setAlignmentX(LEFT_ALIGNMENT);
        confirm.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        confirm.setPreferredSize(new Dimension(100, 38));
        content.add(confirm);

        add(content, BorderLayout.CENTER);
        for (JLabel label : new JLabel[]{priceValue, totalValue, cashAfterValue, heldValue}) {
            label.setHorizontalAlignment(SwingConstants.RIGHT);
        }
        styleForType();
        refreshTexts();
    }

    // ------------------------------------------------------------ public API

    /** Shows a different stock in the ticket. */
    public void setStock(Stock newStock) {
        this.stock = newStock;
        error.setText(" ");
        refreshTexts();
    }

    /** Called on every market tick with the live price, cash and share count. */
    public void refresh(Stock liveStock, BigDecimal newCash, int newHeld) {
        this.stock = liveStock;
        this.cash = newCash;
        this.held = newHeld;
        refreshTexts();
    }

    public void setType(TransactionType newType) {
        this.type = newType;
        (newType == TransactionType.BUY ? buyTab : sellTab).setSelected(true);
        error.setText(" ");
        styleForType();
        refreshTexts();
    }

    public void focusQuantity() {
        quantity.requestFocusInWindow();
        quantity.selectAll();
    }

    // ------------------------------------------------------------ behaviour

    private void submit() {
        if (stock == null) {
            return;
        }
        String message = handler.submit(type, stock.getSymbol(), quantity.getText());
        if (message != null) {
            error.setText("<html><body style='width:230px'>" + escapeHtml(message) + "</body></html>");
        } else {
            error.setText(" ");
        }
    }

    private void onQuantityEdited() {
        error.setText(" ");
        refreshTexts();
    }

    private void step(int delta) {
        int current = 0;
        try {
            current = Validator.parseQuantity(quantity.getText());
        } catch (TradingException ex) {
            current = 0;
        }
        int next = Math.max(1, Math.min(Validator.MAX_QUANTITY, current + delta));
        quantity.setText(String.valueOf(next));
    }

    private void fillMax() {
        if (stock == null) {
            return;
        }
        long max = type == TransactionType.BUY
                ? cash.divide(stock.getPrice(), 0, RoundingMode.DOWN).longValue()
                : held;
        max = Math.min(max, Validator.MAX_QUANTITY);
        if (max < 1) {
            error.setText(type == TransactionType.BUY
                    ? "Your cash is not enough to buy even one share."
                    : "You do not own any shares of " + stock.getSymbol() + ".");
            return;
        }
        quantity.setText(String.valueOf(max));
    }

    private void refreshTexts() {
        boolean buying = type == TransactionType.BUY;
        totalCaption.setText(buying ? "Estimated cost" : "Estimated proceeds");
        confirm.setEnabled(stock != null);
        if (stock == null) {
            subtitle.setText("Select a stock to trade");
            confirm.setText(buying ? "Buy" : "Sell");
            return;
        }
        subtitle.setText(stock.getSymbol() + "  |  market order at the live price");
        BigDecimal price = stock.getPrice();
        priceValue.setText(Money.format(price));
        heldValue.setText(held + (held == 1 ? " share" : " shares"));
        try {
            int qty = Validator.parseQuantity(quantity.getText());
            BigDecimal total = price.multiply(BigDecimal.valueOf(qty));
            totalValue.setText(Money.format(total));
            BigDecimal after = buying ? cash.subtract(total) : cash.add(total);
            cashAfterValue.setText(Money.format(after));
            cashAfterValue.setForeground(after.signum() < 0 ? Theme.loss() : null);
            confirm.setText((buying ? "Buy " : "Sell ") + qty + " " + stock.getSymbol());
        } catch (TradingException ex) {
            totalValue.setText("-");
            cashAfterValue.setText("-");
            cashAfterValue.setForeground(null);
            confirm.setText(buying ? "Buy " + stock.getSymbol() : "Sell " + stock.getSymbol());
        }
    }

    private void styleForType() {
        Buttons.styleNeutral(buyTab);
        Buttons.styleNeutral(sellTab);
        if (type == TransactionType.BUY) {
            Buttons.styleBuy(buyTab);
            Buttons.styleBuy(confirm);
        } else {
            Buttons.styleSell(sellTab);
            Buttons.styleSell(confirm);
        }
    }

    // ------------------------------------------------------------ helpers

    private static JPanel summaryRow(JLabel caption, JLabel value) {
        caption.setForeground(Theme.textSecondary());
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        row.add(caption, BorderLayout.WEST);
        row.add(value, BorderLayout.CENTER);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height + 2));
        return row;
    }

    private static void left(javax.swing.JComponent component) {
        component.setAlignmentX(LEFT_ALIGNMENT);
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}
