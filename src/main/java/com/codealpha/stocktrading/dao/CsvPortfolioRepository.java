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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * Stores the portfolio in five small CSV files inside one folder:
 * <pre>
 * account.csv       name,startingBalance,cash,realizedProfit
 * holdings.csv      symbol,quantity,investedAmount
 * transactions.csv  id,time,type,symbol,quantity,price,total,realizedPnl
 * snapshots.csv     time,equity
 * prices.csv        symbol,price
 * </pre>
 * Every file is written atomically (see {@link CsvFiles}). Damaged rows in the history files are
 * skipped with a warning; a damaged account file is renamed to *.corrupt so it is never lost.
 */
public class CsvPortfolioRepository implements PortfolioRepository {

    private static final Logger LOG = Logger.getLogger(CsvPortfolioRepository.class.getName());

    private static final String ACCOUNT_HEADER = "name,startingBalance,cash,realizedProfit";
    private static final String HOLDINGS_HEADER = "symbol,quantity,investedAmount";
    private static final String TRANSACTIONS_HEADER = "id,time,type,symbol,quantity,price,total,realizedPnl";
    private static final String SNAPSHOTS_HEADER = "time,equity";
    private static final String PRICES_HEADER = "symbol,price";

    private final Path directory;

    public CsvPortfolioRepository(Path directory) {
        this.directory = directory;
    }

    @Override
    public String getLocation() {
        return directory.toAbsolutePath().toString();
    }

    private Path file(String name) {
        return directory.resolve(name);
    }

    // ------------------------------------------------------------------- load

    @Override
    public PersistedState load() {
        Path accountFile = file("account.csv");
        if (!Files.exists(accountFile)) {
            return null;
        }

        User user;
        try {
            user = readAccount(accountFile);
        } catch (IllegalArgumentException ex) {
            quarantine(accountFile, ex);
            return null;
        }

        List<Holding> holdings = readRows(file("holdings.csv"), HOLDINGS_HEADER, 3, f -> {
            int quantity = Integer.parseInt(f[1].trim());
            BigDecimal invested = Money.of(f[2]);
            if (f[0].isBlank() || quantity < 1 || invested.signum() < 0) {
                throw new IllegalArgumentException("invalid holding");
            }
            return new Holding(f[0].trim(), quantity, invested);
        });

        List<Transaction> transactions = readRows(file("transactions.csv"), TRANSACTIONS_HEADER, 8, f -> {
            int quantity = Integer.parseInt(f[4].trim());
            if (quantity < 1) {
                throw new IllegalArgumentException("invalid quantity");
            }
            return new Transaction(Long.parseLong(f[0].trim()), LocalDateTime.parse(f[1].trim()),
                    TransactionType.valueOf(f[2].trim()), f[3].trim(), quantity,
                    Money.of(f[5]), Money.of(f[6]), Money.of(f[7]));
        });

        List<PortfolioSnapshot> snapshots = readRows(file("snapshots.csv"), SNAPSHOTS_HEADER, 2,
                f -> new PortfolioSnapshot(LocalDateTime.parse(f[0].trim()), Money.of(f[1])));

        Map<String, BigDecimal> prices = new LinkedHashMap<>();
        for (String[] row : readRows(file("prices.csv"), PRICES_HEADER, 2, f -> new String[]{f[0].trim(), f[1].trim()})) {
            try {
                BigDecimal price = Money.of(row[1]);
                if (price.signum() > 0) {
                    prices.put(row[0], price);
                }
            } catch (NumberFormatException ex) {
                LOG.warning("Skipping bad price for " + row[0]);
            }
        }

        return new PersistedState(user, holdings, transactions, snapshots, prices);
    }

    private User readAccount(Path accountFile) {
        List<String> dataLines = CsvFiles.readLines(accountFile).stream()
                .filter(line -> !line.isBlank() && !line.startsWith("name,"))
                .toList();
        if (dataLines.size() != 1) {
            throw new IllegalArgumentException("account file must contain exactly one account row");
        }
        String[] f = dataLines.get(0).replace("\uFEFF", "").split(",", -1);
        if (f.length != 4 || f[0].isBlank()) {
            throw new IllegalArgumentException("account row has wrong format");
        }
        BigDecimal starting = Money.of(f[1]);
        BigDecimal cash = Money.of(f[2]);
        BigDecimal realized = Money.of(f[3]);
        if (starting.signum() <= 0 || cash.signum() < 0) {
            throw new IllegalArgumentException("account balance is invalid");
        }
        return new User(f[0].trim(), starting, cash, realized);
    }

    /** Renames a damaged file so the app can start fresh without destroying the evidence. */
    private void quarantine(Path badFile, Exception cause) {
        Path target = badFile.resolveSibling(badFile.getFileName() + ".corrupt");
        LOG.warning("Account file is damaged (" + cause.getMessage() + "). Moving it to " + target);
        try {
            Files.move(badFile, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new DataAccessException("The saved account is damaged and could not be moved aside:\n"
                    + badFile.toAbsolutePath(), ex);
        }
    }

    private <T> List<T> readRows(Path file, String header, int fieldCount, Function<String[], T> parser) {
        List<T> rows = new ArrayList<>();
        List<String> lines = CsvFiles.readLines(file);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).replace("\uFEFF", "");
            if (line.isBlank() || line.startsWith(header)) {
                continue;
            }
            try {
                String[] fields = line.split(",", -1);
                if (fields.length != fieldCount) {
                    throw new IllegalArgumentException("expected " + fieldCount + " fields");
                }
                rows.add(parser.apply(fields));
            } catch (RuntimeException ex) {
                // One damaged row must never stop the app from starting.
                LOG.warning("Skipping malformed line " + (i + 1) + " in " + file + ": " + ex.getMessage());
            }
        }
        return rows;
    }

    // ------------------------------------------------------------------- save

    @Override
    public void save(PersistedState state) {
        User user = state.user();
        CsvFiles.writeAtomic(file("account.csv"), List.of(ACCOUNT_HEADER,
                user.getName() + "," + plain(user.getStartingBalance()) + "," + plain(user.getCash())
                        + "," + plain(user.getRealizedProfit())));

        List<String> holdings = new ArrayList<>();
        holdings.add(HOLDINGS_HEADER);
        for (Holding h : state.holdings()) {
            holdings.add(h.getSymbol() + "," + h.getQuantity() + "," + plain(h.getInvestedAmount()));
        }
        CsvFiles.writeAtomic(file("holdings.csv"), holdings);

        List<String> transactions = new ArrayList<>();
        transactions.add(TRANSACTIONS_HEADER);
        for (Transaction t : state.transactions()) {
            transactions.add(t.id() + "," + t.time() + "," + t.type() + "," + t.symbol() + "," + t.quantity()
                    + "," + plain(t.price()) + "," + plain(t.total()) + "," + plain(t.realizedPnl()));
        }
        CsvFiles.writeAtomic(file("transactions.csv"), transactions);

        List<String> snapshots = new ArrayList<>();
        snapshots.add(SNAPSHOTS_HEADER);
        for (PortfolioSnapshot s : state.snapshots()) {
            snapshots.add(s.time() + "," + plain(s.equity()));
        }
        CsvFiles.writeAtomic(file("snapshots.csv"), snapshots);

        List<String> prices = new ArrayList<>();
        prices.add(PRICES_HEADER);
        state.prices().forEach((symbol, price) -> prices.add(symbol + "," + plain(price)));
        CsvFiles.writeAtomic(file("prices.csv"), prices);
    }

    private static String plain(BigDecimal value) {
        return value.toPlainString();
    }
}
