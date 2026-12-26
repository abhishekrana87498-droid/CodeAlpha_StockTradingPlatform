package com.codealpha.stocktrading.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Everything that is written to disk: the account, holdings, history and the last market prices. */
public record PersistedState(
        User user,
        List<Holding> holdings,
        List<Transaction> transactions,
        List<PortfolioSnapshot> snapshots,
        Map<String, BigDecimal> prices) {
}
