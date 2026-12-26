package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.controller.TradingController;
import com.codealpha.stocktrading.model.Stock;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Stocks as a grid of animated cards. Used twice: the Market page (every stock, with sector chips,
 * search and sorting) and the Watchlist page (only starred stocks, bigger cards).
 */
public class StockGridPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final String ALL = "All";
    private static final String[] SORTS = {"Default order", "Top gainers", "Top losers", "Price: high to low",
            "A to Z"};

    private final transient TradingController controller;
    private final boolean watchlistOnly;
    private final transient Map<String, StockCard> cards = new LinkedHashMap<>();
    private final ScrollColumn grid;
    private final JTextField searchField = new JTextField();
    private final JComboBox<String> sortBox = new JComboBox<>(SORTS);
    private final JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    private final transient javax.swing.ButtonGroup chipGroup = new javax.swing.ButtonGroup();
    private final transient Set<String> sectors = new TreeSet<>();
    private final transient Timer flashTimer;
    private String sector = ALL;
    private String selectedSymbol;
    private transient Set<String> lastWatch = Set.of();
    private transient List<StockCard> shownOrder = List.of();

    public StockGridPanel(TradingController controller, boolean watchlistOnly) {
        super(new BorderLayout(0, 14));
        this.controller = controller;
        this.watchlistOnly = watchlistOnly;
        setOpaque(false);

        grid = new ScrollColumn(new CardGridLayout(watchlistOnly ? 300 : 236, watchlistOnly ? 172 : 140, 14)) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getComponentCount() == 0) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    try {
                        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                        g2.setColor(Theme.textSecondary());
                        String msg = watchlistOnly && searchField.getText().isBlank()
                                ? "Your watchlist is empty. Open the Market page and click the star on a card."
                                : "No stock matches your search.";
                        FontMetrics fm = g2.getFontMetrics();
                        g2.drawString(msg, Math.max(12, (getWidth() - fm.stringWidth(msg)) / 2), 60);
                    } finally {
                        g2.dispose();
                    }
                }
            }
        };

        searchField.putClientProperty("JTextField.placeholderText", "Search by symbol or company...");
        searchField.putClientProperty("JTextField.showClearButton", true);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                rebuild();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                rebuild();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                rebuild();
            }
        });
        sortBox.addActionListener(e -> rebuild());
        sortBox.setPreferredSize(new Dimension(170, 32));

        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        top.add(searchField, BorderLayout.CENTER);
        top.add(sortBox, BorderLayout.EAST);

        chips.setOpaque(false);
        JPanel header = new JPanel(new BorderLayout(0, 6));
        header.setOpaque(false);
        header.add(top, BorderLayout.NORTH);
        if (!watchlistOnly) {
            JScrollPane chipScroll = new JScrollPane(chips, JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                    JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            chipScroll.setBorder(BorderFactory.createEmptyBorder());
            chipScroll.setOpaque(false);
            chipScroll.getViewport().setOpaque(false);
            chipScroll.setPreferredSize(new Dimension(100, 48));
            chipScroll.getHorizontalScrollBar().setUnitIncrement(24);
            header.add(chipScroll, BorderLayout.CENTER);
            addChip(ALL);
        }

        grid.addComponentListener(new java.awt.event.ComponentAdapter() {
            private int lastWidth;

            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                if (grid.getWidth() != lastWidth) {
                    lastWidth = grid.getWidth();
                    grid.revalidate();
                }
            }
        });
        JScrollPane scroll = new JScrollPane(grid);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(28);

        add(new Reveal(header), BorderLayout.NORTH);
        add(new Reveal(scroll), BorderLayout.CENTER);

        flashTimer = new Timer(50, e -> {
            for (StockCard card : shownOrder) {
                if (card.isFlashing()) {
                    card.repaint();
                }
            }
        });
        flashTimer.start();
    }

    private void addChip(String name) {
        JToggleButton chip = Buttons.tab(name);
        chip.setSelected(name.equals(sector));
        chip.addActionListener(e -> {
            sector = name;
            rebuild();
        });
        chipGroup.add(chip);
        chips.add(chip);
    }

    /** Pushes new prices into the cards without disturbing selection or scroll position. */
    public void update(List<Stock> stocks, Map<String, Integer> held, Set<String> watch) {
        boolean structure = false;
        for (Stock stock : stocks) {
            StockCard card = cards.get(stock.getSymbol());
            if (card == null) {
                card = new StockCard(watchlistOnly, this::select, controller::onToggleWatch, controller::onBuy);
                cards.put(stock.getSymbol(), card);
                card.setSelected(stock.getSymbol().equals(selectedSymbol));
                structure = true;
                if (!watchlistOnly && sectors.add(stock.getSector())) {
                    addChip(stock.getSector());
                    chips.revalidate();
                }
            }
            card.update(stock, held.getOrDefault(stock.getSymbol(), 0), watch.contains(stock.getSymbol()));
        }
        if (structure || !watch.equals(lastWatch) || sortNeedsRefresh()) {
            lastWatch = Set.copyOf(watch);
            rebuild();
        }
    }

    private boolean sortNeedsRefresh() {
        return sortBox.getSelectedIndex() >= 1 && sortBox.getSelectedIndex() <= 3;
    }

    private void select(String symbol) {
        controller.onStockSelected(symbol);
    }

    /** Highlights the card of a stock (called when the chart changes). */
    public void selectSymbol(String symbol) {
        if (symbol.equals(selectedSymbol)) {
            return;
        }
        selectedSymbol = symbol;
        for (StockCard card : cards.values()) {
            card.setSelected(card.symbol().equals(symbol));
        }
    }

    public void selectFirstIfNone() {
        if (selectedSymbol == null && !shownOrder.isEmpty()) {
            controller.onStockSelected(shownOrder.get(0).symbol());
        }
    }

    private void rebuild() {
        String text = searchField.getText().trim().toLowerCase(Locale.ROOT);
        List<StockCard> visible = new ArrayList<>();
        for (StockCard card : cards.values()) {
            Stock stock = card.stock();
            if (stock == null) {
                continue;
            }
            if (watchlistOnly && !lastWatch.contains(stock.getSymbol())) {
                continue;
            }
            if (!ALL.equals(sector) && !watchlistOnly && !sector.equals(stock.getSector())) {
                continue;
            }
            if (!text.isEmpty() && !stock.getSymbol().toLowerCase(Locale.ROOT).contains(text)
                    && !stock.getName().toLowerCase(Locale.ROOT).contains(text)) {
                continue;
            }
            visible.add(card);
        }
        Comparator<StockCard> order = switch (sortBox.getSelectedIndex()) {
            case 1 -> Comparator.comparingDouble((StockCard c) -> c.stock().getChangePercent()).reversed();
            case 2 -> Comparator.comparingDouble((StockCard c) -> c.stock().getChangePercent());
            case 3 -> Comparator.comparing((StockCard c) -> c.stock().getPrice()).reversed();
            case 4 -> Comparator.comparing(StockCard::symbol);
            default -> null;
        };
        if (order != null) {
            visible.sort(order);
        }
        if (visible.equals(shownOrder)) {
            return;
        }
        shownOrder = visible;
        grid.removeAll();
        for (StockCard card : visible) {
            grid.add(card);
        }
        grid.revalidate();
        grid.repaint();
    }

    // ------------------------------------------------------------------ layout

    /** Lays the visible cards out in as many equal columns as fit the width. */
    private static final class CardGridLayout implements LayoutManager {
        private final int minWidth;
        private final int cardHeight;
        private final int gap;

        CardGridLayout(int minWidth, int cardHeight, int gap) {
            this.minWidth = minWidth;
            this.cardHeight = cardHeight;
            this.gap = gap;
        }

        private int columns(int width) {
            return Math.max(1, (width + gap) / (minWidth + gap));
        }

        @Override
        public void addLayoutComponent(String name, Component comp) {
            // not used
        }

        @Override
        public void removeLayoutComponent(Component comp) {
            // not used
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            int count = parent.getComponentCount();
            int width = parent.getWidth() > 0 ? parent.getWidth() : 3 * minWidth;
            int cols = columns(width);
            int rows = (count + cols - 1) / cols;
            return new Dimension(minWidth, Math.max(0, rows * (cardHeight + gap) - gap) + 8);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return new Dimension(minWidth, 0);
        }

        @Override
        public void layoutContainer(Container parent) {
            Insets in = parent.getInsets();
            int width = parent.getWidth() - in.left - in.right;
            int cols = columns(width);
            int cardWidth = (width - gap * (cols - 1)) / cols;
            for (int i = 0; i < parent.getComponentCount(); i++) {
                int col = i % cols;
                int row = i / cols;
                parent.getComponent(i).setBounds(in.left + col * (cardWidth + gap),
                        in.top + row * (cardHeight + gap), cardWidth, cardHeight);
            }
        }
    }
}
