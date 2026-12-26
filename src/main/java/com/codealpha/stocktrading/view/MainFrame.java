package com.codealpha.stocktrading.view;

import com.codealpha.stocktrading.controller.TradingController;
import com.codealpha.stocktrading.model.HoldingView;
import com.codealpha.stocktrading.model.PortfolioSnapshot;
import com.codealpha.stocktrading.model.PortfolioSummary;
import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.model.Transaction;
import com.codealpha.stocktrading.model.TransactionType;
import com.codealpha.stocktrading.util.Money;
import com.formdev.flatlaf.FlatLaf;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Main window (the "View" of MVC). It only builds the screen and shows what the controller gives
 * it; it contains no trading logic.
 * <p>
 * Layout: sidebar on the left; on the right the page title, a toast banner, five KPI cards and the
 * current page. The pages Market, Portfolio and Watchlist share a trade column (price chart plus
 * order ticket) on the right edge.
 */
public class MainFrame extends JFrame {

    public static final String PAGE_DASHBOARD = "DASHBOARD";
    public static final String TAB_MARKET = "MARKET";
    public static final String TAB_PORTFOLIO = "PORTFOLIO";
    public static final String TAB_WATCHLIST = "WATCHLIST";
    public static final String TAB_HISTORY = "HISTORY";

    private static final long serialVersionUID = 1L;
    private static final int TRADE_COLUMN_WIDTH = 372;

    private final transient TradingController controller;

    private final StatCard cashCard = new StatCard("CASH BALANCE", Theme.INDIGO);
    private final StatCard valueCard = new StatCard("PORTFOLIO VALUE", Theme.BLUE);
    private final StatCard equityCard = new StatCard("TOTAL EQUITY", Theme.VIOLET);
    private final StatCard pnlCard = new StatCard("TOTAL P/L", Theme.EMERALD);
    private final StatCard realizedCard = new StatCard("REALIZED P/L", Theme.AMBER);

    private final Sidebar sidebar;
    private final JLabel pageTitle = new JLabel();
    private final SecondaryLabel pageSubtitle = new SecondaryLabel(" ");
    private final Toast toast = new Toast();

    private final DashboardPanel dashboardPanel = new DashboardPanel();
    private final StockGridPanel marketPanel;
    private final StockGridPanel watchlistPanel;
    private final PortfolioPanel portfolioPanel;
    private final HistoryPanel historyPanel;
    private final LineChart priceChart = new LineChart("Select a stock", 240);
    private final OrderTicket ticket;
    private final JPanel tradeColumn = new JPanel(new GridBagLayout());
    private final PageHost pages = new PageHost();
    private final SecondaryLabel statusLabel = new SecondaryLabel("Starting...");
    private int stockCount;
    private String currentPage = PAGE_DASHBOARD;
    private final Celebration celebration = new Celebration();
    private JPanel cardsRow;
    private JButton pauseButton;
    private JButton themeButton;

    public MainFrame(TradingController controller) {
        super("CodeAlpha | Stock Trading Platform");
        this.controller = controller;
        this.marketPanel = new StockGridPanel(controller, false);
        this.watchlistPanel = new StockGridPanel(controller, true);
        this.portfolioPanel = new PortfolioPanel(controller);
        this.historyPanel = new HistoryPanel(controller);
        this.ticket = new OrderTicket(controller::onPlaceOrder);
        this.sidebar = new Sidebar(this::showTab);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                controller.onExit();
            }
        });

        priceChart.setEmptyMessage("Select a stock to see its price chart");
        priceChart.setYFormat(v -> Money.format(v, 2));

        setContentPane(buildContent());
        setGlassPane(celebration);
        setMinimumSize(new Dimension(1180, 700));
        // usable screen area = without the Windows taskbar
        Rectangle screen = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.min(1480, screen.width);
        int height = Math.min(900, screen.height);
        setSize(width, height);
        setLocation(screen.x + (screen.width - width) / 2, screen.y + (screen.height - height) / 2);
        if (screen.height < 860) {
            setExtendedState(MAXIMIZED_BOTH);   // small laptop screens: use every pixel
        }
        showTab(PAGE_DASHBOARD);
    }

    // ------------------------------------------------------------------- layout

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.add(sidebar, BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout(0, 14));
        main.setBorder(new EmptyBorder(16, 24, 8, 24));

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        JPanel header = buildHeader();
        header.setAlignmentX(LEFT_ALIGNMENT);
        toast.setAlignmentX(LEFT_ALIGNMENT);
        JPanel cards = buildCards();
        cards.setAlignmentX(LEFT_ALIGNMENT);
        north.add(header);
        north.add(javax.swing.Box.createVerticalStrut(10));
        north.add(toast);
        north.add(javax.swing.Box.createVerticalStrut(4));
        north.add(cards);

        main.add(north, BorderLayout.NORTH);
        main.add(buildBody(), BorderLayout.CENTER);
        main.add(statusLabel, BorderLayout.SOUTH);
        root.add(main, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);

        pageTitle.putClientProperty("FlatLaf.styleClass", "h1");

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        pageTitle.setAlignmentX(LEFT_ALIGNMENT);
        pageSubtitle.setAlignmentX(LEFT_ALIGNMENT);
        titles.add(pageTitle);
        titles.add(pageSubtitle);

        pauseButton = Buttons.secondary("Pause Market", e -> controller.onToggleMarket());
        JButton resetButton = Buttons.danger("Reset Account", e -> controller.onResetAccount());
        themeButton = Buttons.secondary("Light Mode", e -> toggleTheme());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(pauseButton);
        actions.add(resetButton);
        actions.add(themeButton);

        header.add(titles, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildCards() {
        JPanel row = new JPanel(new GridLayout(1, 5, 16, 0));
        row.setOpaque(false);
        row.add(new Reveal(cashCard));
        row.add(new Reveal(valueCard));
        row.add(new Reveal(equityCard));
        row.add(new Reveal(pnlCard));
        row.add(new Reveal(realizedCard));
        cardsRow = row;
        return row;
    }

    private JPanel buildBody() {
        pages.addPage(PAGE_DASHBOARD, dashboardPanel);
        pages.addPage(TAB_MARKET, marketPanel);
        pages.addPage(TAB_PORTFOLIO, portfolioPanel);
        pages.addPage(TAB_WATCHLIST, watchlistPanel);
        pages.addPage(TAB_HISTORY, historyPanel);

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.gridx = 0;
        gc.weightx = 1;
        gc.weighty = 1;
        gc.gridy = 0;
        gc.insets = new Insets(0, 0, 8, 0);
        tradeColumn.add(priceChart, gc);
        gc.gridy = 1;
        gc.weighty = 0;
        gc.insets = new Insets(8, 0, 0, 0);
        tradeColumn.add(ticket, gc);
        tradeColumn.setOpaque(false);
        tradeColumn.setPreferredSize(new Dimension(TRADE_COLUMN_WIDTH, 100));

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        body.add(pages, BorderLayout.CENTER);
        body.add(tradeColumn, BorderLayout.EAST);
        return body;
    }

    private static CardPanel card(JPanel content) {
        CardPanel card = new CardPanel(new BorderLayout());
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    // ----------------------------------------------- methods called by the controller

    /** Switches to a page (PAGE_DASHBOARD, TAB_MARKET, TAB_PORTFOLIO, TAB_WATCHLIST or TAB_HISTORY). */
    public void showTab(String page) {
        currentPage = page;
        sidebar.select(page);
        pages.show(page);
        boolean trading = TAB_MARKET.equals(page) || TAB_PORTFOLIO.equals(page) || TAB_WATCHLIST.equals(page);
        tradeColumn.setVisible(trading);
        // the five KPI cards belong to the overview pages; the grid pages use the space for stocks
        boolean kpi = PAGE_DASHBOARD.equals(page) || TAB_PORTFOLIO.equals(page);
        boolean kpiWasHidden = !cardsRow.isVisible();
        cardsRow.setVisible(kpi);
        if (kpi && kpiWasHidden) {
            java.util.List<Reveal> reveals = new ArrayList<>();
            Reveal.collect(cardsRow, reveals);
            int delay = 0;
            for (Reveal r : reveals) {
                r.play(delay);
                delay += 60;
            }
        }
        switch (page) {
            case PAGE_DASHBOARD -> setTitles("Dashboard", "Your account, performance and the market at a glance");
            case TAB_MARKET -> setTitles("Market", marketSubtitle());
            case TAB_PORTFOLIO -> setTitles("Portfolio", "What you hold right now and how it is performing");
            case TAB_WATCHLIST -> setTitles("Watchlist", "The stocks you starred, saved in the database");
            default -> setTitles("History", "Every order you have placed");
        }
        revalidate();
        repaint();
    }

    private String marketSubtitle() {
        return stockCount == 0 ? "Live simulated prices"
                : "Live simulated prices for " + stockCount + " NSE-style stocks";
    }

    private void setTitles(String title, String subtitle) {
        pageTitle.setText(title);
        pageSubtitle.setText(subtitle);
    }

    public void showMarket(List<Stock> stocks, Map<String, Integer> held, Set<String> watch) {
        if (stockCount != stocks.size()) {
            stockCount = stocks.size();
            if (TAB_MARKET.equals(currentPage)) {
                pageSubtitle.setText(marketSubtitle());
            }
        }
        marketPanel.update(stocks, held, watch);
        watchlistPanel.update(stocks, held, watch);
        dashboardPanel.showMovers(stocks);
    }

    public void selectFirstStockIfNone() {
        marketPanel.selectFirstIfNone();
    }

    public void showHoldings(List<HoldingView> holdings) {
        portfolioPanel.setRows(holdings);
        dashboardPanel.showAllocation(holdings);
    }

    public void showTransactions(List<Transaction> transactions) {
        historyPanel.setRows(transactions);
        dashboardPanel.showRecent(transactions);
    }

    public void showSummary(PortfolioSummary s) {
        cashCard.update(s.cash(), Money::format, "Available to trade", null);
        valueCard.update(s.holdingsValue(), Money::format,
                s.holdingCount() == 0 ? "No holdings yet"
                        : s.holdingCount() + (s.holdingCount() == 1 ? " stock held" : " stocks held"), null);
        equityCard.update(s.totalEquity(), Money::format, "Started with " + Money.format(s.startingBalance()), null);
        pnlCard.update(s.totalPnl(), Money::formatSigned,
                Money.formatPercent(s.totalReturnPercent()) + " overall return",
                Theme.pnlColor(s.totalPnl().signum()));
        realizedCard.update(s.realizedPnl(), Money::formatSigned,
                "Unrealized: " + Money.formatSigned(s.unrealizedPnl()), Theme.pnlColor(s.realizedPnl().signum()));
    }

    /** Draws the price chart of one stock and points the order ticket at it, or clears both. */
    public void showPriceChart(Stock stock) {
        if (stock == null) {
            priceChart.setTitle("Select a stock");
            priceChart.clear();
            ticket.setStock(null);
            return;
        }
        List<Double> values = new ArrayList<>();
        for (BigDecimal price : stock.getHistory()) {
            values.add(price.doubleValue());
        }
        priceChart.setTitle(stock.getSymbol() + "  |  " + stock.getName());
        priceChart.setData(values, "older", "now");
        double percent = stock.getChangePercent();
        priceChart.setHeadline(Money.format(stock.getPrice()) + "  " + Money.formatPercent(percent),
                Theme.pnlColor(Math.abs(percent) < 0.004 ? 0 : (percent > 0 ? 1 : -1)));
        marketPanel.selectSymbol(stock.getSymbol());
        watchlistPanel.selectSymbol(stock.getSymbol());
        portfolioPanel.selectSymbol(stock.getSymbol());
    }

    /** Confetti after a successful order, bursting from the order ticket. */
    public void celebrate(TransactionType type) {
        java.awt.Point origin;
        if (ticket.isShowing()) {
            origin = javax.swing.SwingUtilities.convertPoint(ticket, ticket.getWidth() / 2, ticket.getHeight() / 2,
                    celebration);
        } else {
            origin = new java.awt.Point(getWidth() / 2, getHeight() / 2);
        }
        celebration.burst(origin.x, origin.y, type == TransactionType.BUY);
    }

    /** Live price, cash and share count for the order ticket. */
    public void showTicket(Stock stock, BigDecimal cash, int held) {
        ticket.refresh(stock, cash, held);
    }

    /** Switches the ticket to BUY or SELL and puts the cursor into the quantity field. */
    public void focusTicket(TransactionType type) {
        ticket.setType(type);
        ticket.focusQuantity();
    }

    public void showEquityChart(List<PortfolioSnapshot> snapshots, PortfolioSummary summary) {
        dashboardPanel.showEquity(snapshots, summary);
    }

    public void showToast(String message) {
        toast.show(message);
    }

    public void setMarketRunning(boolean running) {
        pauseButton.setText(running ? "Pause Market" : "Resume Market");
        sidebar.setLive(running);
    }

    public void setStatus(String message) {
        statusLabel.setText(message);
    }

    public void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    public void showInfo(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public boolean confirm(String title, String message) {
        int choice = JOptionPane.showConfirmDialog(this, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return choice == JOptionPane.YES_OPTION;
    }

    /** Closes the window and ends the program. */
    public void exit() {
        dispose();
        System.exit(0);
    }

    // ------------------------------------------------------------------- theme

    private void toggleTheme() {
        Theme.apply(!Theme.isDark());
        FlatLaf.updateUI();
        themeButton.setText(Theme.isDark() ? "Light Mode" : "Dark Mode");
        repaint();
    }
}
