package com.codealpha.stocktrading.dao;

import com.codealpha.stocktrading.model.Holding;
import com.codealpha.stocktrading.model.PersistedState;
import com.codealpha.stocktrading.model.PortfolioSnapshot;
import com.codealpha.stocktrading.model.Transaction;
import com.codealpha.stocktrading.model.TransactionType;
import com.codealpha.stocktrading.model.User;
import com.codealpha.stocktrading.util.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs against a real temporary SQLite file (needs the sqlite-jdbc driver from pom.xml). */
class SqlitePortfolioRepositoryTest {

    @TempDir
    Path tempDir;

    private static PersistedState sampleState() {
        User user = new User("Abhishek Rana", Money.of("1000000"), Money.of("987654.32"), Money.of("123.45"));
        List<Holding> holdings = List.of(new Holding("RELIANCE", 10, Money.of("28500.00")));
        LocalDateTime time = LocalDateTime.of(2026, 12, 23, 10, 30, 15);
        List<Transaction> transactions = List.of(
                new Transaction(1, time, TransactionType.BUY, "RELIANCE", 10, Money.of("2850.00"),
                        Money.of("28500.00"), Money.ZERO),
                new Transaction(2, time.plusMinutes(5), TransactionType.SELL, "TCS", 2, Money.of("3900.50"),
                        Money.of("7801.00"), Money.of("-12.34")));
        List<PortfolioSnapshot> snapshots = List.of(
                new PortfolioSnapshot(time, Money.of("1000000.00")),
                new PortfolioSnapshot(time.plusSeconds(10), Money.of("1000250.75")));
        Map<String, BigDecimal> prices = Map.of("RELIANCE", Money.of("2861.25"));
        return new PersistedState(user, holdings, transactions, snapshots, prices);
    }

    @Test
    void freshDatabaseHasNoAccount() {
        SqlitePortfolioRepository repo = new SqlitePortfolioRepository(tempDir.resolve("db").resolve("p.db"));
        assertFalse(repo.hasAccount());
        assertNull(repo.load());
    }

    @Test
    void saveThenLoadRoundTripKeepsEverythingExactly() {
        SqlitePortfolioRepository repo = new SqlitePortfolioRepository(tempDir.resolve("p.db"));
        repo.save(sampleState());
        assertTrue(repo.hasAccount());

        PersistedState loaded = repo.load();
        assertNotNull(loaded);
        assertEquals("Abhishek Rana", loaded.user().getName());
        assertEquals(0, Money.of("987654.32").compareTo(loaded.user().getCash()));
        assertEquals(0, Money.of("123.45").compareTo(loaded.user().getRealizedProfit()));
        assertEquals(1, loaded.holdings().size());
        assertEquals(10, loaded.holdings().get(0).getQuantity());
        assertEquals(2, loaded.transactions().size());
        assertEquals(TransactionType.SELL, loaded.transactions().get(1).type());
        assertEquals(0, Money.of("-12.34").compareTo(loaded.transactions().get(1).realizedPnl()));
        assertEquals(2, loaded.snapshots().size());
        assertEquals(0, Money.of("2861.25").compareTo(loaded.prices().get("RELIANCE")));
    }

    @Test
    void savingTwiceReplacesTheOldRowsInsteadOfDuplicatingThem() {
        SqlitePortfolioRepository repo = new SqlitePortfolioRepository(tempDir.resolve("p.db"));
        repo.save(sampleState());
        repo.save(sampleState());
        PersistedState loaded = repo.load();
        assertEquals(1, loaded.holdings().size());
        assertEquals(2, loaded.transactions().size());
        assertEquals(2, loaded.snapshots().size());
    }

    @Test
    void dataSurvivesReopeningTheDatabaseFile() {
        Path file = tempDir.resolve("p.db");
        new SqlitePortfolioRepository(file).save(sampleState());
        PersistedState loaded = new SqlitePortfolioRepository(file).load();
        assertNotNull(loaded);
        assertEquals(2, loaded.transactions().size());
    }

    @Test
    void watchlistIsStoredSeparatelyAndReplacedOnSave() {
        SqlitePortfolioRepository repo = new SqlitePortfolioRepository(tempDir.resolve("p.db"));
        assertTrue(repo.loadWatchlist().isEmpty());

        Set<String> first = new LinkedHashSet<>(List.of("TCS", "INFY"));
        repo.saveWatchlist(first);
        assertEquals(Set.of("TCS", "INFY"), repo.loadWatchlist());

        repo.saveWatchlist(Set.of("SBIN"));
        assertEquals(Set.of("SBIN"), repo.loadWatchlist());
    }
}
