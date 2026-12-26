# 📈 TradeSim - Stock Trading Platform (Java Swing + SQLite)

**Live demo (runs in the browser):** https://codealphastocktradingplatform.vercel.app/

A desktop **stock trading simulator** built with **Java 17, Swing, FlatLaf and SQLite**. Practice buying and selling with ₹10,00,000 of virtual money in a live, simulated market, and track your portfolio performance over time.

> Built as **Task: Stock Trading Platform** for the **CodeAlpha Java Programming Internship**.

> ⚠️ **Disclaimer:** All prices are **simulated** (random walk). This is NOT real market data and NOT financial advice.

---

## ✨ Features

| Page | What you get |
|---|---|
| **Dashboard** | KPI cards, portfolio value chart, top gainers/losers, allocation bar, recent orders |
| **Market** | 76 live simulated NSE-style stocks from 10 sectors with search, trend sparklines, flashing price cells, star to watch |
| **Portfolio** | Holdings, average cost, current value, P/L and return %, allocation bar |
| **Watchlist** | Your starred stocks (saved in the database) |
| **History** | Order statistics (orders, win rate, best/worst trade), full order list, **Export CSV** |

Shared by Market, Portfolio and Watchlist: a **price chart** (hover for values) and an inline **order ticket** (Buy/Sell switch, quantity stepper, Max, live cost estimate, cash after order, inline errors).

Also: dark/light theme, pause/resume market, reset account, confirmation toast after each order.

## 🎞 Animations

- Smooth cross-fade when you switch pages
- KPI numbers count up/down to the new value
- Price cells flash green/red when the price changes
- Charts draw themselves from left to right when a stock is selected
- Allocation bar grows in, the "market is live" dot pulses, toast slides in

## 🗄 Database (SQLite)

Everything is stored in **one file: `data/portfolio.db`** (created automatically).

| Table | Content |
|---|---|
| `account` | name, starting balance, cash, realized profit |
| `holdings` | symbol, quantity, invested amount |
| `transactions` | every BUY/SELL order |
| `snapshots` | portfolio value over time (for the chart) |
| `prices` | last market prices |
| `watchlist` | starred stocks |

- Money is stored as exact text (`BigDecimal`), so there are no floating point errors.
- Every save runs in **one database transaction** (all or nothing). A failed save **rolls back** the trade.
- Data saved by the older CSV version is **imported automatically** the first time.
- If SQLite cannot be opened, the app falls back to CSV files so it still starts.

## 🌟 Standout points (for LinkedIn / interviews)

1. **Realistic market simulation** – mean-reverting random walk with per-stock volatility.
2. **Money-safe design** – `BigDecimal` everywhere, SQLite transactions, rollback of failed trades.
3. **Polished UI** – custom Java2D charts, sparklines and animations, no chart library.

## 🛠 Tech Stack

| Area | Choice |
|---|---|
| Language | Java 17+ |
| UI | Swing + FlatLaf 3.5.4 + custom Java2D painting |
| Architecture | MVC + Service + Repository (DAO) |
| Database | SQLite via JDBC (`sqlite-jdbc`) |
| Build | Maven (shaded runnable JAR) |
| Tests | JUnit 5 |

## 📁 Project Structure

```
CodeAlpha_StockTradingPlatform
├── pom.xml
└── src
    ├── main
    │   ├── java/com/codealpha/stocktrading
    │   │   ├── Main.java
    │   │   ├── model        Stock, User, Holding, Transaction, TradeStats, ...
    │   │   ├── exception    TradingException, DataAccessException
    │   │   ├── util         Money, Validator
    │   │   ├── dao          PortfolioRepository (interface)
    │   │   │                SqlitePortfolioRepository, CsvPortfolioRepository, CsvFiles
    │   │   ├── service      StockCatalog, MarketService, TradingService
    │   │   ├── controller   TradingController
    │   │   └── view         MainFrame, Sidebar, PageHost, DashboardPanel, StockTablePanel,
    │   │                    PortfolioPanel, HistoryPanel, OrderTicket, LineChart, AllocationBar,
    │   │                    MoversPanel, StatCard, Toast, Animator, Theme, ...
    │   └── resources        FlatLaf theme properties
    └── test                 TradingServiceTest, MarketServiceTest, TradeStatsTest,
                             SqlitePortfolioRepositoryTest, CsvPortfolioRepositoryTest,
                             ValidatorTest, MoneyTest
```

## 🚀 How to Run

**Requirements:** JDK 17 or newer and Maven 3.8+ (`java -version` and `mvn -version` must both work). Internet is needed once, to download the dependencies.

```bash
git clone https://github.com/abhishekrana87498-droid/CodeAlpha_StockTradingPlatform.git
cd CodeAlpha_StockTradingPlatform

mvn clean package
java -jar target/stock-trading-platform.jar
```

On Windows (cmd) use `target\stock-trading-platform.jar`.
On Java 24/25 you may see a native-access warning; hide it with:

```bash
java --enable-native-access=ALL-UNNAMED -jar target/stock-trading-platform.jar
```

Run only the tests: `mvn test`

The database is created in the `data/` folder next to where you start the app. Delete `data/` (or use **Reset Account**) to start fresh.

## 🧠 How Trading Works

- Orders execute at the current market price. Quantity must be 1 – 100,000.
- Buying needs enough cash; selling needs enough shares (otherwise a clear error is shown).
- Average price = total invested ÷ quantity. Realized P/L is booked only when you sell.

## 👤 Author

**Abhishek Rana** – BCA (AI & Data Science), Poornima University, Jaipur

- GitHub: [abhishekrana87498-droid](https://github.com/abhishekrana87498-droid)
- LinkedIn: [abhishekrana360](https://www.linkedin.com/in/abhishekrana360)

## 📄 License

Free to use for learning purposes.


## v2.2 - New look per page

- **Market:** animated stock cards (sparkline, price flash, hover lift), sector chips, search and sorting
- **Portfolio:** animated donut chart plus one card per holding with Buy / Sell buttons
- **Watchlist:** larger cards for your starred stocks
- **History:** timeline of all orders
- Page slide + fade transitions, staggered card entrance, confetti after a successful Buy / Sell