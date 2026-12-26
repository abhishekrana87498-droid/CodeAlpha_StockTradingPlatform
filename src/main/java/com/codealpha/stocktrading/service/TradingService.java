package com.codealpha.stocktrading.service;

import com.codealpha.stocktrading.dao.PortfolioRepository;
import com.codealpha.stocktrading.exception.DataAccessException;
import com.codealpha.stocktrading.exception.TradingException;
import com.codealpha.stocktrading.model.Holding;
import com.codealpha.stocktrading.model.HoldingView;
import com.codealpha.stocktrading.model.PersistedState;
import com.codealpha.stocktrading.model.PortfolioSnapshot;
import com.codealpha.stocktrading.model.PortfolioSummary;
import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.model.Transaction;
import com.codealpha.stocktrading.model.TransactionType;
import com.codealpha.stocktrading.model.User;
import com.codealpha.stocktrading.util.Money;
import com.codealpha.stocktrading.util.Validator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Business logic of the platform: buying and selling, portfolio valuation, profit/loss and the
 * performance history.
 * <p>
 * Every trade is saved through the {@link PortfolioRepository}. If saving fails, the trade is
 * rolled back, so the screen never shows data that is not on disk.
 */
public class TradingService {

    public static final BigDecimal DEFAULT_BALANCE = Money.of("1000000");
    public static final String DEFAULT_USER = "Trader";
    public static final int MAX_SNAPSHOTS = 1500;

    /** A performance point is recorded every 5 market ticks. */
    static final int SNAPSHOT_EVERY_TICKS = 5;
    /** The data is auto-saved every 30 market ticks. */
    static final int AUTOSAVE_EVERY_TICKS = 30;

    private static final Logger LOG = Logger.getLogger(TradingService.class.getName());

    private final MarketService market;
    private final PortfolioRepository repository;
    private final Clock clock;

    private User user = new User(DEFAULT_USER, DEFAULT_BALANCE);
    private final Map<String, Holding> holdings = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private final List<PortfolioSnapshot> snapshots = new ArrayList<>();
    private final Set<String> watchlist = new LinkedHashSet<>();
    private long nextId = 1;
    private int tickCount;

    public TradingService(MarketService market, PortfolioRepository repository, Clock clock) {
        this.market = market;
        this.repository = repository;
        this.clock = clock;
    }

    public TradingService(MarketService market, PortfolioRepository repository) {
        this(market, repository, Clock.systemDefaultZone());
    }

    // ------------------------------------------------------------------ loading / saving

    /** Loads the saved account, or creates a fresh one on the first launch. */
    public void load() {
        PersistedState state = repository.load();
        holdings.clear();
        transactions.clear();
        snapshots.clear();
        tickCount = 0;

        if (state == null) {
            user = new User(DEFAULT_USER, DEFAULT_BALANCE);
            nextId = 1;
        } else {
            user = state.user();
            for (Holding holding : state.holdings()) {
                if (market.find(holding.getSymbol()).isPresent()) {
                    holdings.put(holding.getSymbol(), holding);
                } else {
                    LOG.warning("Ignoring holding of unknown symbol " + holding.getSymbol());
                }
            }
            transactions.addAll(state.transactions());
            snapshots.addAll(state.snapshots());
            market.restorePrices(state.prices());
            nextId = transactions.stream().mapToLong(Transaction::id).max().orElse(0L) + 1;
        }
        recordSnapshot();
        watchlist.clear();
        try {
            for (String symbol : repository.loadWatchlist()) {
                if (market.find(symbol).isPresent()) {
                    watchlist.add(symbol);
                }
            }
        } catch (DataAccessException ex) {
            LOG.warning("Could not load the watchlist: " + ex.getMessage());
        }
    }

    public void save() {
        repository.save(new PersistedState(user, new ArrayList<>(holdings.values()),
                new ArrayList<>(transactions), new ArrayList<>(snapshots), market.snapshotPrices()));
    }

    // ------------------------------------------------------------------------ watchlist

    /** Stars or un-stars a stock and stores the change. @return true when the stock is now starred */
    public boolean toggleWatchlist(String symbol) {
        Stock stock = requireKnownStock(symbol);
        String key = stock.getSymbol();
        boolean added = watchlist.add(key);
        if (!added) {
            watchlist.remove(key);
        }
        try {
            repository.saveWatchlist(new LinkedHashSet<>(watchlist));
        } catch (DataAccessException ex) {
            // undo, so the screen never shows a star that is not stored
            if (added) {
                watchlist.remove(key);
            } else {
                watchlist.add(key);
            }
            throw ex;
        }
        return added;
    }

    public Set<String> getWatchlist() {
        return Set.copyOf(watchlist);
    }

    public String getDataLocation() {
        return repository.getLocation();
    }

    // ------------------------------------------------------------------------- trading

    public Transaction buy(String symbol, int quantity) throws TradingException {
        Stock stock = requireStock(symbol);
        Validator.checkQuantity(quantity);

        BigDecimal price = stock.getPrice();
        BigDecimal total = price.multiply(BigDecimal.valueOf(quantity));

        Backup backup = backup();
        try {
            user.debit(total);   // throws when there is not enough cash
            holdings.computeIfAbsent(stock.getSymbol(), s -> new Holding(s, 0, Money.ZERO))
                    .addShares(quantity, price);
            Transaction tx = new Transaction(nextId++, now(), TransactionType.BUY, stock.getSymbol(),
                    quantity, price, total, Money.ZERO);
            transactions.add(tx);
            recordSnapshot();
            saveOrRollback(backup);
            return tx;
        } catch (TradingException ex) {
            restore(backup);
            throw ex;
        }
    }

    public Transaction sell(String symbol, int quantity) throws TradingException {
        Stock stock = requireStock(symbol);
        Validator.checkQuantity(quantity);

        Holding holding = holdings.get(stock.getSymbol());
        int held = holding == null ? 0 : holding.getQuantity();
        if (held == 0) {
            throw new TradingException("You do not own any shares of " + stock.getSymbol() + ".");
        }
        if (quantity > held) {
            throw new TradingException("You own only " + held + " shares of " + stock.getSymbol()
                    + ", so you can not sell " + quantity + ".");
        }

        BigDecimal price = stock.getPrice();
        BigDecimal proceeds = price.multiply(BigDecimal.valueOf(quantity));

        Backup backup = backup();
        BigDecimal cost = holding.removeShares(quantity);
        if (holding.getQuantity() == 0) {
            holdings.remove(stock.getSymbol());
        }
        BigDecimal realized = proceeds.subtract(cost);
        user.credit(proceeds);
        user.addRealizedProfit(realized);
        Transaction tx = new Transaction(nextId++, now(), TransactionType.SELL, stock.getSymbol(),
                quantity, price, proceeds, realized);
        transactions.add(tx);
        recordSnapshot();
        saveOrRollback(backup);
        return tx;
    }

    /** Deletes all holdings and history and gives the user the starting balance again. */
    public void resetAccount() {
        Backup backup = backup();
        user = new User(user.getName(), user.getStartingBalance());
        holdings.clear();
        transactions.clear();
        snapshots.clear();
        nextId = 1;
        recordSnapshot();
        saveOrRollback(backup);
    }

    // --------------------------------------------------------------------- market ticks

    /**
     * Must be called after every {@link MarketService#tick()}. Records performance points and
     * auto-saves from time to time.
     *
     * @throws DataAccessException when the auto-save fails (the app keeps running)
     */
    public void onMarketTick() {
        tickCount++;
        if (tickCount % SNAPSHOT_EVERY_TICKS == 0) {
            recordSnapshot();
        }
        if (tickCount % AUTOSAVE_EVERY_TICKS == 0) {
            save();
        }
    }

    // -------------------------------------------------------------------------- queries

    public User getUser() {
        return user;
    }

    public BigDecimal getCash() {
        return user.getCash();
    }

    public int getHeldQuantity(String symbol) {
        Holding holding = symbol == null ? null : holdings.get(symbol);
        return holding == null ? 0 : holding.getQuantity();
    }

    public Map<String, Integer> getHeldQuantities() {
        Map<String, Integer> result = new LinkedHashMap<>();
        holdings.forEach((symbol, holding) -> result.put(symbol, holding.getQuantity()));
        return result;
    }

    public PortfolioSummary getSummary() {
        BigDecimal value = Money.ZERO;
        BigDecimal invested = Money.ZERO;
        for (Holding holding : holdings.values()) {
            Stock stock = requireKnownStock(holding.getSymbol());
            value = value.add(stock.getPrice().multiply(BigDecimal.valueOf(holding.getQuantity())));
            invested = invested.add(holding.getInvestedAmount());
        }
        BigDecimal equity = user.getCash().add(value);
        BigDecimal totalPnl = equity.subtract(user.getStartingBalance());
        double returnPercent = user.getStartingBalance().signum() == 0 ? 0.0
                : totalPnl.divide(user.getStartingBalance(), 6, RoundingMode.HALF_UP).doubleValue() * 100.0;
        return new PortfolioSummary(user.getCash(), value, invested, value.subtract(invested),
                user.getRealizedProfit(), equity, totalPnl, returnPercent, user.getStartingBalance(),
                holdings.size());
    }

    public List<HoldingView> getHoldingViews() {
        List<HoldingView> views = new ArrayList<>();
        for (Holding holding : holdings.values()) {
            Stock stock = requireKnownStock(holding.getSymbol());
            BigDecimal value = stock.getPrice().multiply(BigDecimal.valueOf(holding.getQuantity()));
            BigDecimal pnl = value.subtract(holding.getInvestedAmount());
            double pnlPercent = holding.getInvestedAmount().signum() == 0 ? 0.0
                    : pnl.divide(holding.getInvestedAmount(), 6, RoundingMode.HALF_UP).doubleValue() * 100.0;
            views.add(new HoldingView(stock.getSymbol(), stock.getName(), holding.getQuantity(),
                    holding.getAverageCost(), stock.getPrice(), holding.getInvestedAmount(), value, pnl,
                    pnlPercent));
        }
        return views;
    }

    /** All executed orders, newest first. */
    public List<Transaction> getTransactions() {
        List<Transaction> copy = new ArrayList<>(transactions);
        Collections.reverse(copy);
        return copy;
    }

    /** Performance history, oldest first. */
    public List<PortfolioSnapshot> getSnapshots() {
        return List.copyOf(snapshots);
    }

    // ------------------------------------------------------------------------- helpers

    private Stock requireStock(String symbol) throws TradingException {
        return market.find(symbol)
                .orElseThrow(() -> new TradingException("Unknown stock symbol: " + symbol));
    }

    private Stock requireKnownStock(String symbol) {
        return market.find(symbol)
                .orElseThrow(() -> new IllegalStateException("Holding for unknown stock " + symbol));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).withNano(0);
    }

    private void recordSnapshot() {
        snapshots.add(new PortfolioSnapshot(now(), getSummary().totalEquity()));
        while (snapshots.size() > MAX_SNAPSHOTS) {
            snapshots.remove(0);
        }
    }

    // --- rollback support: a copy of the full state taken before every change

    private record Backup(User user, Map<String, Holding> holdings, List<Transaction> transactions,
                          List<PortfolioSnapshot> snapshots, long nextId) {
    }

    private Backup backup() {
        Map<String, Holding> holdingsCopy = new LinkedHashMap<>();
        holdings.forEach((symbol, holding) -> holdingsCopy.put(symbol, holding.copy()));
        return new Backup(user.copy(), holdingsCopy, new ArrayList<>(transactions),
                new ArrayList<>(snapshots), nextId);
    }

    private void restore(Backup backup) {
        user = backup.user();
        holdings.clear();
        holdings.putAll(backup.holdings());
        transactions.clear();
        transactions.addAll(backup.transactions());
        snapshots.clear();
        snapshots.addAll(backup.snapshots());
        nextId = backup.nextId();
    }

    private void saveOrRollback(Backup backup) {
        try {
            save();
        } catch (DataAccessException ex) {
            restore(backup);
            throw ex;
        }
    }
}
