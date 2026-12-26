package com.codealpha.stocktrading.controller;

import com.codealpha.stocktrading.exception.DataAccessException;
import com.codealpha.stocktrading.exception.TradingException;
import com.codealpha.stocktrading.model.PortfolioSummary;
import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.model.Transaction;
import com.codealpha.stocktrading.model.TransactionType;
import com.codealpha.stocktrading.service.MarketService;
import com.codealpha.stocktrading.service.TradingService;
import com.codealpha.stocktrading.util.Money;
import com.codealpha.stocktrading.util.Validator;
import com.codealpha.stocktrading.view.MainFrame;

import javax.swing.Timer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The "Controller" of MVC. It reacts to clicks coming from the view, calls the services, runs the
 * market clock and tells the view what to show next. All error handling that the user should see
 * (message dialogs, status bar text) is centralised here.
 * <p>
 * Everything runs on the Swing event thread, so the model needs no locking.
 */
public class TradingController {

    /** The market moves every 2 seconds. */
    private static final int TICK_MILLIS = 2000;

    private final TradingService service;
    private final MarketService market;
    private MainFrame view;
    private Timer timer;
    private boolean running = true;
    private String chartSymbol;

    public TradingController(TradingService service, MarketService market) {
        this.service = service;
        this.market = market;
    }

    public void setView(MainFrame view) {
        this.view = view;
    }

    /** Loads the saved account, fills the screen and starts the market clock. */
    public void start() {
        try {
            service.load();
        } catch (DataAccessException ex) {
            view.showError("Could not load saved data",
                    ex.getMessage() + "\n\nThe application will close to protect your saved files.");
            view.exit();
            return;
        }
        chartSymbol = market.getStocks().get(0).getSymbol();
        refreshAll();
        view.selectFirstStockIfNone();
        setRunningStatus();

        timer = new Timer(TICK_MILLIS, e -> onTick());
        timer.start();
    }

    /** One step of the market clock: new prices, new portfolio values, auto-save. */
    public void onTick() {
        market.tick();
        try {
            service.onMarketTick();
        } catch (DataAccessException ex) {
            view.setStatus("Auto-save failed: " + firstLine(ex.getMessage()));
        }
        refreshLive();
    }

    /** Reloads every part of the screen from the services (used after changes made outside the UI). */
    public void refresh() {
        refreshAll();
    }

    // ------------------------------------------------------------------- actions

    public void onStockSelected(String symbol) {
        if (symbol == null) {
            return;
        }
        chartSymbol = symbol;
        Stock stock = market.find(symbol).orElse(null);
        view.showPriceChart(stock);
        showTicket();
    }

    /** Selects the stock and prepares the order ticket for buying it. */
    public void onBuy(String symbol) {
        prepareTicket(TransactionType.BUY, symbol);
    }

    /** Selects the stock and prepares the order ticket for selling it. */
    public void onSell(String symbol) {
        prepareTicket(TransactionType.SELL, symbol);
    }

    /** Stars or un-stars a stock in the watchlist (saved in the database). */
    public void onToggleWatch(String symbol) {
        try {
            boolean added = service.toggleWatchlist(symbol);
            view.setStatus((added ? "Added " : "Removed ") + symbol + (added ? " to" : " from") + " your watchlist.");
        } catch (DataAccessException ex) {
            view.showError("Could not save the watchlist", ex.getMessage());
        }
        view.showMarket(market.getStocks(), service.getHeldQuantities(), service.getWatchlist());
    }

    public void onToggleMarket() {
        running = !running;
        if (timer != null) {
            if (running) {
                timer.start();
            } else {
                timer.stop();
            }
        }
        view.setMarketRunning(running);
        setRunningStatus();
    }

    public void onResetAccount() {
        boolean confirmed = view.confirm("Reset account",
                "Delete all holdings and order history and restore the starting balance of "
                        + Money.format(service.getUser().getStartingBalance()) + "?\nThis cannot be undone.");
        if (!confirmed) {
            return;
        }
        try {
            service.resetAccount();
            refreshAll();
            view.setStatus("Account reset. You can start trading again.");
        } catch (DataAccessException ex) {
            view.showError("Could not save changes", ex.getMessage());
            refreshAll();
        }
    }

    /** Called when the window is closed: saves the data first. */
    public void onExit() {
        if (timer != null) {
            timer.stop();
        }
        try {
            service.save();
            view.exit();
        } catch (DataAccessException ex) {
            boolean exitAnyway = view.confirm("Could not save your data",
                    ex.getMessage() + "\n\nExit anyway? Changes since the last save will be lost.");
            if (exitAnyway) {
                view.exit();
            } else if (timer != null && running) {
                timer.start();
            }
        }
    }

    // ------------------------------------------------------------------- orders

    private void prepareTicket(TransactionType type, String symbol) {
        if (symbol == null) {
            view.showInfo("No stock selected", "Please select a stock in the table first.");
            return;
        }
        if (market.find(symbol).isEmpty()) {
            view.showInfo("Unknown stock", "The stock " + symbol + " is not available.");
            return;
        }
        onStockSelected(symbol);
        view.focusTicket(type);
    }

    /**
     * Called by the order ticket.
     *
     * @return null when the order was executed, otherwise the error message for the ticket
     */
    public String onPlaceOrder(TransactionType type, String symbol, String quantityText) {
        try {
            int quantity = Validator.parseQuantity(quantityText);
            Transaction tx = type == TransactionType.BUY
                    ? service.buy(symbol, quantity)
                    : service.sell(symbol, quantity);
            String message = describe(tx);
            refreshAll();
            view.setStatus(message);
            view.showToast(message);
            view.celebrate(type);
            return null;
        } catch (TradingException ex) {
            return ex.getMessage();
        } catch (DataAccessException ex) {
            refreshAll();
            return "The order was cancelled because your data could not be saved:\n" + ex.getMessage();
        }
    }

    /** Writes all orders (oldest first) to a CSV file chosen by the user. */
    public void onExportHistory(Path file) {
        List<String> lines = new ArrayList<>();
        lines.add("id,time,type,symbol,quantity,price,total,realizedPnl");
        List<Transaction> newestFirst = service.getTransactions();
        for (int i = newestFirst.size() - 1; i >= 0; i--) {
            Transaction t = newestFirst.get(i);
            lines.add(t.id() + "," + t.time() + "," + t.type() + "," + t.symbol() + "," + t.quantity() + ","
                    + t.price().toPlainString() + "," + t.total().toPlainString() + ","
                    + t.realizedPnl().toPlainString());
        }
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
            view.showToast("Exported " + newestFirst.size() + " orders to " + file.getFileName());
        } catch (IOException ex) {
            view.showError("Export failed", "Could not write the file:\n" + file + "\n" + ex.getMessage());
        }
    }

    private static String describe(Transaction tx) {
        String text = (tx.type() == TransactionType.BUY ? "Bought " : "Sold ") + tx.quantity() + " "
                + tx.symbol() + " at " + Money.format(tx.price()) + " (total " + Money.format(tx.total()) + ")";
        if (tx.type() == TransactionType.SELL) {
            text += ", realized P/L " + Money.formatSigned(tx.realizedPnl());
        }
        return text + ".";
    }

    // ------------------------------------------------------------------- refresh

    /** Everything that changes with the market: prices, cards, holdings, charts. */
    private void refreshLive() {
        view.showMarket(market.getStocks(), service.getHeldQuantities(), service.getWatchlist());
        Stock charted = market.find(chartSymbol).orElse(null);
        view.showPriceChart(charted);
        showTicket();
        PortfolioSummary summary = service.getSummary();
        view.showSummary(summary);
        view.showHoldings(service.getHoldingViews());
        view.showEquityChart(service.getSnapshots(), summary);
    }

    /** Live data plus the order history (which only changes when an order is executed). */
    private void refreshAll() {
        refreshLive();
        view.showTransactions(service.getTransactions());
    }

    private void showTicket() {
        market.find(chartSymbol).ifPresent(stock ->
                view.showTicket(stock, service.getCash(), service.getHeldQuantity(stock.getSymbol())));
    }

    private void setRunningStatus() {
        view.setStatus((running ? "Market is LIVE (prices update every 2 seconds)" : "Market is PAUSED")
                + "   |   Data folder: " + service.getDataLocation());
    }

    private static String firstLine(String text) {
        int newline = text.indexOf('\n');
        return newline < 0 ? text : text.substring(0, newline);
    }
}
