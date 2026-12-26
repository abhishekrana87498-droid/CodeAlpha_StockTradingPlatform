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

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvPortfolioRepositoryTest {

    @TempDir
    Path tempDir;

    private static PersistedState sampleState() {
        User user = new User("Abhishek Rana", Money.of("1000000"), Money.of("987654.32"), Money.of("123.45"));
        List<Holding> holdings = List.of(new Holding("RELIANCE", 10, Money.of("28500.00")));
        LocalDateTime time = LocalDateTime.of(2026, 12, 21, 10, 30, 15);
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
    void emptyFolderLoadsAsNull() {
        assertNull(new CsvPortfolioRepository(tempDir.resolve("none")).load());
    }

    @Test
    void saveThenLoadRoundTripKeepsEverything() {
        CsvPortfolioRepository repo = new CsvPortfolioRepository(tempDir.resolve("nested").resolve("data"));
        repo.save(sampleState());

        PersistedState loaded = repo.load();
        assertNotNull(loaded);
        assertEquals("Abhishek Rana", loaded.user().getName());
        assertEquals(0, Money.of("987654.32").compareTo(loaded.user().getCash()));
        assertEquals(0, Money.of("123.45").compareTo(loaded.user().getRealizedProfit()));
        assertEquals(0, Money.of("1000000").compareTo(loaded.user().getStartingBalance()));

        assertEquals(1, loaded.holdings().size());
        assertEquals(10, loaded.holdings().get(0).getQuantity());
        assertEquals(0, Money.of("2850.00").compareTo(loaded.holdings().get(0).getAverageCost()));

        assertEquals(2, loaded.transactions().size());
        Transaction sell = loaded.transactions().get(1);
        assertEquals(TransactionType.SELL, sell.type());
        assertEquals(0, Money.of("-12.34").compareTo(sell.realizedPnl()));
        assertEquals(LocalDateTime.of(2026, 12, 21, 10, 35, 15), sell.time());

        assertEquals(2, loaded.snapshots().size());
        assertEquals(0, Money.of("1000250.75").compareTo(loaded.snapshots().get(1).equity()));
        assertEquals(0, Money.of("2861.25").compareTo(loaded.prices().get("RELIANCE")));
    }

    @Test
    void damagedAccountFileIsMovedAsideAndTreatedAsFirstLaunch() throws IOException {
        Path dir = tempDir.resolve("data");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("account.csv"), "name,startingBalance,cash,realizedProfit\nTrader,abc,5,0\n",
                StandardCharsets.UTF_8);

        CsvPortfolioRepository repo = new CsvPortfolioRepository(dir);
        assertNull(repo.load());
        assertTrue(Files.exists(dir.resolve("account.csv.corrupt")));
        assertTrue(Files.notExists(dir.resolve("account.csv")));
    }

    @Test
    void negativeCashCountsAsDamaged() throws IOException {
        Path dir = tempDir.resolve("data");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("account.csv"),
                "name,startingBalance,cash,realizedProfit\nTrader,1000000.00,-5.00,0.00\n", StandardCharsets.UTF_8);
        assertNull(new CsvPortfolioRepository(dir).load());
    }

    @Test
    void malformedHistoryRowsAreSkipped() throws IOException {
        Path dir = tempDir.resolve("data");
        CsvPortfolioRepository repo = new CsvPortfolioRepository(dir);
        repo.save(sampleState());

        Files.writeString(dir.resolve("holdings.csv"), String.join("\n",
                "symbol,quantity,investedAmount",
                "TCS,5,19500.00",
                "broken-row",
                "INFY,abc,100.00",
                "SBIN,-3,100.00",
                ""), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("snapshots.csv"), String.join("\n",
                "time,equity",
                "not-a-time,100",
                "2026-12-21T11:00:00,1000000.00",
                ""), StandardCharsets.UTF_8);

        PersistedState loaded = repo.load();
        assertEquals(1, loaded.holdings().size());
        assertEquals("TCS", loaded.holdings().get(0).getSymbol());
        assertEquals(1, loaded.snapshots().size());
    }

    @Test
    void noTemporaryFilesAreLeftBehind() throws IOException {
        Path dir = tempDir.resolve("data");
        new CsvPortfolioRepository(dir).save(sampleState());

        try (var files = Files.list(dir)) {
            assertTrue(files.allMatch(p -> p.getFileName().toString().endsWith(".csv")));
        }
        try (var files = Files.list(dir)) {
            assertEquals(5, files.count());
        }
    }
}
