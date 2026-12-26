package com.codealpha.stocktrading.service;

import com.codealpha.stocktrading.dao.PortfolioRepository;
import com.codealpha.stocktrading.exception.DataAccessException;
import com.codealpha.stocktrading.exception.TradingException;
import com.codealpha.stocktrading.model.HoldingView;
import com.codealpha.stocktrading.model.PersistedState;
import com.codealpha.stocktrading.model.PortfolioSummary;
import com.codealpha.stocktrading.model.Stock;
import com.codealpha.stocktrading.model.Transaction;
import com.codealpha.stocktrading.model.TransactionType;
import com.codealpha.stocktrading.util.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TradingServiceTest {

    /** In-memory repository, so the tests never touch the disk. */
    private static class FakeRepository implements PortfolioRepository {
        PersistedState stored;
        java.util.Set<String> watchlist = new java.util.LinkedHashSet<>();
        boolean failOnSave;
        boolean failOnWatchlist;
        int saveCount;

        @Override
        public PersistedState load() {
            return stored;
        }

        @Override
        public void save(PersistedState state) {
            if (failOnSave) {
                throw new DataAccessException("disk full", new RuntimeException("simulated"));
            }
            saveCount++;
            stored = state;
        }

        @Override
        public java.util.Set<String> loadWatchlist() {
            return new java.util.LinkedHashSet<>(watchlist);
        }

        @Override
        public void saveWatchlist(java.util.Set<String> symbols) {
            if (failOnWatchlist) {
                throw new DataAccessException("disk full", new RuntimeException("simulated"));
            }
            watchlist = new java.util.LinkedHashSet<>(symbols);
        }

        @Override
        public String getLocation() {
            return "memory";
        }
    }

    private FakeRepository repository;
    private MarketService market;
    private Stock aaa;
    private Stock bbb;
    private TradingService service;

    @BeforeEach
    void setUp() {
        aaa = new Stock("AAA", "Alpha Corp", "Tech", Money.of("100.00"), 0.002);
        bbb = new Stock("BBB", "Beta Ltd", "Energy", Money.of("50.00"), 0.002);
        market = new MarketService(List.of(aaa, bbb), new Random(1));
        repository = new FakeRepository();
        service = new TradingService(market, repository);
        service.load();
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, Money.of(expected).compareTo(actual), "expected " + expected + " but was " + actual);
    }

    @Test
    void freshAccountStartsWithDefaultBalance() {
        assertMoney("1000000.00", service.getCash());
        assertEquals(0, service.getHeldQuantities().size());
        assertEquals(1, service.getSnapshots().size());
    }

    @Test
    void buyReducesCashAndCreatesHolding() throws TradingException {
        Transaction tx = service.buy("AAA", 10);

        assertMoney("999000.00", service.getCash());
        assertEquals(10, service.getHeldQuantity("AAA"));
        assertEquals(TransactionType.BUY, tx.type());
        assertMoney("1000.00", tx.total());

        HoldingView view = service.getHoldingViews().get(0);
        assertMoney("100.00", view.averageCost());
        assertMoney("0.00", view.pnl());
    }

    @Test
    void symbolIsCaseInsensitive() throws TradingException {
        service.buy("aaa", 1);
        assertEquals(1, service.getHeldQuantity("AAA"));
    }

    @Test
    void buyingAgainAveragesTheCost() throws TradingException {
        service.buy("AAA", 10);
        aaa.updatePrice(Money.of("120.00"));
        service.buy("AAA", 10);

        HoldingView view = service.getHoldingViews().get(0);
        assertEquals(20, view.quantity());
        assertMoney("110.00", view.averageCost());
        assertMoney("2200.00", view.invested());
    }

    @Test
    void sellBooksRealizedProfitAndKeepsRemainingCost() throws TradingException {
        service.buy("AAA", 10);                      // cost 1000
        aaa.updatePrice(Money.of("120.00"));
        Transaction tx = service.sell("AAA", 4);     // proceeds 480, cost of 4 shares = 400

        assertMoney("80.00", tx.realizedPnl());
        assertMoney("80.00", service.getUser().getRealizedProfit());
        assertEquals(6, service.getHeldQuantity("AAA"));
        assertMoney("600.00", service.getHoldingViews().get(0).invested());
        assertMoney("999480.00", service.getCash());
    }

    @Test
    void sellingAtALossBooksNegativeProfit() throws TradingException {
        service.buy("AAA", 10);
        aaa.updatePrice(Money.of("90.00"));
        Transaction tx = service.sell("AAA", 10);

        assertMoney("-100.00", tx.realizedPnl());
        assertEquals(0, service.getHeldQuantity("AAA"));
        assertEquals(0, service.getHoldingViews().size());
        assertMoney("999900.00", service.getCash());
    }

    @Test
    void sellingEverythingRemovesTheHolding() throws TradingException {
        service.buy("BBB", 7);
        service.sell("BBB", 7);
        assertEquals(0, service.getHeldQuantities().size());
    }

    @Test
    void insufficientFundsIsRejectedAndNothingChanges() {
        TradingException ex = assertThrows(TradingException.class, () -> service.buy("AAA", 100_000));
        assertTrue(ex.getMessage().contains("Insufficient funds"));
        assertMoney("1000000.00", service.getCash());
        assertEquals(0, service.getHeldQuantities().size());
        assertEquals(0, service.getTransactions().size());
    }

    @Test
    void cannotSellMoreThanOwnedOrUnowned() throws TradingException {
        assertThrows(TradingException.class, () -> service.sell("AAA", 1));
        service.buy("AAA", 5);
        assertThrows(TradingException.class, () -> service.sell("AAA", 6));
        assertEquals(5, service.getHeldQuantity("AAA"));
    }

    @Test
    void invalidQuantitiesAndSymbolsAreRejected() {
        assertThrows(TradingException.class, () -> service.buy("AAA", 0));
        assertThrows(TradingException.class, () -> service.buy("AAA", -5));
        assertThrows(TradingException.class, () -> service.buy("AAA", 100_001));
        assertThrows(TradingException.class, () -> service.buy("NOPE", 1));
        assertThrows(TradingException.class, () -> service.buy(null, 1));
        assertThrows(TradingException.class, () -> service.sell("AAA", 0));
    }

    @Test
    void summaryAddsUpCorrectly() throws TradingException {
        service.buy("AAA", 10);                      // 1000
        service.buy("BBB", 20);                      // 1000
        aaa.updatePrice(Money.of("110.00"));         // value 1100
        bbb.updatePrice(Money.of("45.00"));          // value 900

        PortfolioSummary s = service.getSummary();
        assertMoney("998000.00", s.cash());
        assertMoney("2000.00", s.holdingsValue());
        assertMoney("2000.00", s.investedAmount());
        assertMoney("0.00", s.unrealizedPnl());
        assertMoney("1000000.00", s.totalEquity());
        assertMoney("0.00", s.totalPnl());
        assertEquals(2, s.holdingCount());

        aaa.updatePrice(Money.of("130.00"));         // AAA value 1300 (+300), BBB value 900 (-100)
        s = service.getSummary();
        assertMoney("2200.00", s.holdingsValue());
        assertMoney("200.00", s.unrealizedPnl());
        assertMoney("1000200.00", s.totalEquity());
        assertMoney("200.00", s.totalPnl());
        assertEquals(0.02, s.totalReturnPercent(), 0.0001);
    }

    @Test
    void everyTradeIsSavedAndTransactionsAreNewestFirst() throws TradingException {
        int before = repository.saveCount;
        service.buy("AAA", 1);
        service.buy("BBB", 2);
        assertEquals(before + 2, repository.saveCount);

        List<Transaction> list = service.getTransactions();
        assertEquals("BBB", list.get(0).symbol());
        assertEquals("AAA", list.get(1).symbol());
        assertEquals(2L, list.get(0).id());
    }

    @Test
    void failedSaveRollsBackBuyAndSell() throws TradingException {
        service.buy("AAA", 10);
        repository.failOnSave = true;

        assertThrows(DataAccessException.class, () -> service.buy("BBB", 5));
        assertEquals(0, service.getHeldQuantity("BBB"));
        assertMoney("999000.00", service.getCash());
        assertEquals(1, service.getTransactions().size());

        assertThrows(DataAccessException.class, () -> service.sell("AAA", 10));
        assertEquals(10, service.getHeldQuantity("AAA"));
        assertMoney("999000.00", service.getCash());
        assertMoney("0.00", service.getUser().getRealizedProfit());
        assertEquals(1, service.getTransactions().size());
    }

    @Test
    void stateSurvivesSaveAndLoad() throws TradingException {
        service.buy("AAA", 10);
        aaa.updatePrice(Money.of("120.00"));
        service.sell("AAA", 3);

        // a second service instance, as if the app was restarted
        Stock aaa2 = new Stock("AAA", "Alpha Corp", "Tech", Money.of("100.00"), 0.002);
        Stock bbb2 = new Stock("BBB", "Beta Ltd", "Energy", Money.of("50.00"), 0.002);
        MarketService market2 = new MarketService(List.of(aaa2, bbb2), new Random(2));
        TradingService restarted = new TradingService(market2, repository);
        restarted.load();

        assertEquals(7, restarted.getHeldQuantity("AAA"));
        assertMoney(service.getCash().toPlainString(), restarted.getCash());
        assertMoney("60.00", restarted.getUser().getRealizedProfit());
        assertEquals(2, restarted.getTransactions().size());
        assertMoney("120.00", aaa2.getPrice());       // market price restored too
        assertMoney("0.00", aaa2.getChange());          // restored price is the new "previous close"
    }

    @Test
    void newTradesAfterRestartGetUniqueIds() throws TradingException {
        service.buy("AAA", 1);
        TradingService restarted = new TradingService(market, repository);
        restarted.load();
        Transaction tx = restarted.buy("AAA", 1);
        assertEquals(2L, tx.id());
    }

    @Test
    void resetAccountRestoresStartingState() throws TradingException {
        service.buy("AAA", 10);
        service.resetAccount();

        assertMoney("1000000.00", service.getCash());
        assertEquals(0, service.getHeldQuantities().size());
        assertEquals(0, service.getTransactions().size());
        assertNotNull(repository.stored);
        assertEquals(0, repository.stored.holdings().size());
    }

    @Test
    void marketTicksRecordSnapshotsAndAutosave() {
        int snapshotsBefore = service.getSnapshots().size();
        int savesBefore = repository.saveCount;
        for (int i = 0; i < TradingService.AUTOSAVE_EVERY_TICKS; i++) {
            market.tick();
            service.onMarketTick();
        }
        assertEquals(snapshotsBefore + TradingService.AUTOSAVE_EVERY_TICKS / TradingService.SNAPSHOT_EVERY_TICKS,
                service.getSnapshots().size());
        assertEquals(savesBefore + 1, repository.saveCount);
    }

    @Test
    void snapshotListIsCapped() {
        for (int i = 0; i < (TradingService.MAX_SNAPSHOTS + 50) * TradingService.SNAPSHOT_EVERY_TICKS; i++) {
            service.onMarketTick();
        }
        assertEquals(TradingService.MAX_SNAPSHOTS, service.getSnapshots().size());
    }

    @Test
    void togglingTheWatchlistAddsRemovesAndStores() {
        assertTrue(service.getWatchlist().isEmpty());
        assertTrue(service.toggleWatchlist("AAA"));
        assertEquals(java.util.Set.of("AAA"), service.getWatchlist());
        assertEquals(java.util.Set.of("AAA"), repository.watchlist);
        assertEquals(false, service.toggleWatchlist("AAA"));
        assertTrue(service.getWatchlist().isEmpty());
        assertTrue(repository.watchlist.isEmpty());
    }

    @Test
    void failedWatchlistSaveIsUndone() {
        repository.failOnWatchlist = true;
        assertThrows(DataAccessException.class, () -> service.toggleWatchlist("BBB"));
        assertTrue(service.getWatchlist().isEmpty());
    }

    @Test
    void savedWatchlistIsLoadedAgainAndUnknownSymbolsAreIgnored() {
        repository.watchlist = new java.util.LinkedHashSet<>(List.of("AAA", "GONE"));
        service.load();
        assertEquals(java.util.Set.of("AAA"), service.getWatchlist());
    }
}
