package com.codealpha.stocktrading.dao;

import com.codealpha.stocktrading.exception.DataAccessException;
import com.codealpha.stocktrading.model.Holding;
import com.codealpha.stocktrading.model.PersistedState;
import com.codealpha.stocktrading.model.PortfolioSnapshot;
import com.codealpha.stocktrading.model.Transaction;
import com.codealpha.stocktrading.model.TransactionType;
import com.codealpha.stocktrading.model.User;
import com.codealpha.stocktrading.util.Money;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Stores the whole portfolio in ONE SQLite database file (for example {@code data/portfolio.db}).
 * <p>
 * Tables: account, holdings, transactions, snapshots, prices, watchlist. Money is stored as TEXT
 * (the exact {@link BigDecimal} string), so no rounding error can creep in the way it could with
 * floating point columns. Every save runs inside one database transaction: either everything is
 * written or nothing is, so a crash can never leave half-saved data.
 * <p>
 * Only plain JDBC ({@code java.sql}) is used. The SQLite driver comes from the sqlite-jdbc library
 * listed in pom.xml.
 */
public class SqlitePortfolioRepository implements PortfolioRepository {

    private static final Logger LOG = Logger.getLogger(SqlitePortfolioRepository.class.getName());

    /** Bump this number when the table layout changes (stored with PRAGMA user_version). */
    private static final int SCHEMA_VERSION = 1;

    private final Path dbFile;
    private final String url;

    /**
     * Opens (and creates, when needed) the database file and its tables.
     *
     * @throws DataAccessException when the file cannot be created or the SQLite driver is missing
     */
    public SqlitePortfolioRepository(Path dbFile) {
        this.dbFile = dbFile.toAbsolutePath();
        this.url = "jdbc:sqlite:" + this.dbFile;
        try {
            Class.forName("org.sqlite.JDBC");   // makes sure the driver is registered, also inside the fat jar
        } catch (ClassNotFoundException ex) {
            throw new DataAccessException("The SQLite driver (sqlite-jdbc) is missing from the classpath.", ex);
        }
        try {
            Path parent = this.dbFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException ex) {
            throw new DataAccessException("Could not create the data folder:\n" + this.dbFile.getParent(), ex);
        }
        createTables();
    }

    @Override
    public String getLocation() {
        return dbFile.toString();
    }

    /** True when the database already holds an account (used to decide whether to import old CSV data). */
    public boolean hasAccount() {
        try (Connection c = open(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM account")) {
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException ex) {
            throw failure("read", ex);
        }
    }

    // ------------------------------------------------------------------- schema

    private Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    private void createTables() {
        try (Connection c = open(); Statement st = c.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS account ("
                    + "id INTEGER PRIMARY KEY CHECK (id = 1),"
                    + "name TEXT NOT NULL,"
                    + "starting_balance TEXT NOT NULL,"
                    + "cash TEXT NOT NULL,"
                    + "realized_profit TEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS holdings ("
                    + "symbol TEXT PRIMARY KEY,"
                    + "quantity INTEGER NOT NULL CHECK (quantity > 0),"
                    + "invested TEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS transactions ("
                    + "id INTEGER PRIMARY KEY,"
                    + "time TEXT NOT NULL,"
                    + "type TEXT NOT NULL CHECK (type IN ('BUY','SELL')),"
                    + "symbol TEXT NOT NULL,"
                    + "quantity INTEGER NOT NULL CHECK (quantity > 0),"
                    + "price TEXT NOT NULL,"
                    + "total TEXT NOT NULL,"
                    + "realized_pnl TEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS snapshots ("
                    + "time TEXT NOT NULL,"
                    + "equity TEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS prices ("
                    + "symbol TEXT PRIMARY KEY,"
                    + "price TEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS watchlist ("
                    + "symbol TEXT PRIMARY KEY)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_transactions_symbol ON transactions(symbol)");
            st.execute("PRAGMA user_version = " + SCHEMA_VERSION);
        } catch (SQLException ex) {
            throw failure("create", ex);
        }
    }

    // --------------------------------------------------------------------- load

    @Override
    public PersistedState load() {
        try (Connection c = open()) {
            User user = readAccount(c);
            if (user == null) {
                return null;
            }
            return new PersistedState(user, readHoldings(c), readTransactions(c), readSnapshots(c), readPrices(c));
        } catch (SQLException | RuntimeException ex) {
            throw failure("read", ex);
        }
    }

    private static User readAccount(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT name, starting_balance, cash, realized_profit FROM account WHERE id = 1")) {
            if (!rs.next()) {
                return null;
            }
            return new User(rs.getString(1), Money.of(rs.getString(2)), Money.of(rs.getString(3)),
                    Money.of(rs.getString(4)));
        }
    }

    private static List<Holding> readHoldings(Connection c) throws SQLException {
        List<Holding> list = new ArrayList<>();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT symbol, quantity, invested FROM holdings ORDER BY symbol")) {
            while (rs.next()) {
                list.add(new Holding(rs.getString(1), rs.getInt(2), Money.of(rs.getString(3))));
            }
        }
        return list;
    }

    private static List<Transaction> readTransactions(Connection c) throws SQLException {
        List<Transaction> list = new ArrayList<>();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, time, type, symbol, quantity, price, total, realized_pnl "
                     + "FROM transactions ORDER BY id")) {
            while (rs.next()) {
                list.add(new Transaction(rs.getLong(1), LocalDateTime.parse(rs.getString(2)),
                        TransactionType.valueOf(rs.getString(3)), rs.getString(4), rs.getInt(5),
                        Money.of(rs.getString(6)), Money.of(rs.getString(7)), Money.of(rs.getString(8))));
            }
        }
        return list;
    }

    private static List<PortfolioSnapshot> readSnapshots(Connection c) throws SQLException {
        List<PortfolioSnapshot> list = new ArrayList<>();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT time, equity FROM snapshots ORDER BY time, rowid")) {
            while (rs.next()) {
                list.add(new PortfolioSnapshot(LocalDateTime.parse(rs.getString(1)), Money.of(rs.getString(2))));
            }
        }
        return list;
    }

    private static Map<String, BigDecimal> readPrices(Connection c) throws SQLException {
        Map<String, BigDecimal> prices = new LinkedHashMap<>();
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT symbol, price FROM prices ORDER BY symbol")) {
            while (rs.next()) {
                BigDecimal price = Money.of(rs.getString(2));
                if (price.signum() > 0) {
                    prices.put(rs.getString(1), price);
                }
            }
        }
        return prices;
    }

    // --------------------------------------------------------------------- save

    @Override
    public void save(PersistedState state) {
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try {
                writeAll(c, state);
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                rollbackQuietly(c);
                throw ex;
            }
        } catch (SQLException | RuntimeException ex) {
            throw failure("save", ex);
        }
    }

    private static void writeAll(Connection c, PersistedState state) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM account");
            st.executeUpdate("DELETE FROM holdings");
            st.executeUpdate("DELETE FROM transactions");
            st.executeUpdate("DELETE FROM snapshots");
            st.executeUpdate("DELETE FROM prices");
        }

        User user = state.user();
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO account (id, name, starting_balance, cash, realized_profit) VALUES (1, ?, ?, ?, ?)")) {
            ps.setString(1, user.getName());
            ps.setString(2, plain(user.getStartingBalance()));
            ps.setString(3, plain(user.getCash()));
            ps.setString(4, plain(user.getRealizedProfit()));
            ps.executeUpdate();
        }

        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO holdings (symbol, quantity, invested) VALUES (?, ?, ?)")) {
            for (Holding h : state.holdings()) {
                ps.setString(1, h.getSymbol());
                ps.setInt(2, h.getQuantity());
                ps.setString(3, plain(h.getInvestedAmount()));
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement ps = c.prepareStatement("INSERT INTO transactions "
                + "(id, time, type, symbol, quantity, price, total, realized_pnl) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            for (Transaction t : state.transactions()) {
                ps.setLong(1, t.id());
                ps.setString(2, t.time().toString());
                ps.setString(3, t.type().name());
                ps.setString(4, t.symbol());
                ps.setInt(5, t.quantity());
                ps.setString(6, plain(t.price()));
                ps.setString(7, plain(t.total()));
                ps.setString(8, plain(t.realizedPnl()));
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement ps = c.prepareStatement("INSERT INTO snapshots (time, equity) VALUES (?, ?)")) {
            for (PortfolioSnapshot s : state.snapshots()) {
                ps.setString(1, s.time().toString());
                ps.setString(2, plain(s.equity()));
                ps.addBatch();
            }
            ps.executeBatch();
        }

        try (PreparedStatement ps = c.prepareStatement("INSERT INTO prices (symbol, price) VALUES (?, ?)")) {
            for (Map.Entry<String, BigDecimal> e : state.prices().entrySet()) {
                ps.setString(1, e.getKey());
                ps.setString(2, plain(e.getValue()));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // ---------------------------------------------------------------- watchlist

    @Override
    public Set<String> loadWatchlist() {
        Set<String> symbols = new LinkedHashSet<>();
        try (Connection c = open(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT symbol FROM watchlist ORDER BY symbol")) {
            while (rs.next()) {
                symbols.add(rs.getString(1));
            }
        } catch (SQLException ex) {
            throw failure("read", ex);
        }
        return symbols;
    }

    @Override
    public void saveWatchlist(Set<String> symbols) {
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement();
                 PreparedStatement ps = c.prepareStatement("INSERT INTO watchlist (symbol) VALUES (?)")) {
                st.executeUpdate("DELETE FROM watchlist");
                for (String symbol : symbols) {
                    ps.setString(1, symbol);
                    ps.addBatch();
                }
                ps.executeBatch();
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                rollbackQuietly(c);
                throw ex;
            }
        } catch (SQLException | RuntimeException ex) {
            throw failure("save", ex);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void rollbackQuietly(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ex) {
            LOG.warning("Rollback failed: " + ex.getMessage());
        }
    }

    private static String plain(BigDecimal value) {
        return value.toPlainString();
    }

    private DataAccessException failure(String action, Exception cause) {
        if (cause instanceof DataAccessException dae) {
            return dae;
        }
        String reason = cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
        return new DataAccessException("Could not " + action + " the database:\n" + dbFile + "\n" + reason, cause);
    }
}
