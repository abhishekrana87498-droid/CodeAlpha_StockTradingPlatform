package com.codealpha.stocktrading.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Total account value (cash + shares) at one moment. A list of these draws the performance chart. */
public record PortfolioSnapshot(LocalDateTime time, BigDecimal equity) {
}
