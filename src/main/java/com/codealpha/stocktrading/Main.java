package com.codealpha.stocktrading;

import com.codealpha.stocktrading.controller.TradingController;
import com.codealpha.stocktrading.dao.CsvPortfolioRepository;
import com.codealpha.stocktrading.dao.PortfolioRepository;
import com.codealpha.stocktrading.dao.SqlitePortfolioRepository;
import com.codealpha.stocktrading.exception.DataAccessException;
import com.codealpha.stocktrading.model.PersistedState;
import com.codealpha.stocktrading.service.MarketService;
import com.codealpha.stocktrading.service.TradingService;
import com.codealpha.stocktrading.view.MainFrame;
import com.codealpha.stocktrading.view.Theme;

import javax.swing.SwingUtilities;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.Logger;

/**
 * Application entry point. Wires the layers together (Repository -> Services -> Controller -> View)
 * and starts the UI on the Swing Event Dispatch Thread.
 */
public final class Main {

    /** Data is stored in a "data" folder next to where the app is started. */
    private static final Path DATA_DIR = Paths.get("data");

    private static final Logger LOG = Logger.getLogger(Main.class.getName());

    private Main() {
    }

    public static void main(String[] args) {
        Theme.install();
        SwingUtilities.invokeLater(() -> {
            Theme.apply(true);   // start in dark mode, the toggle button switches to light

            PortfolioRepository repository = createRepository();
            MarketService market = new MarketService();
            TradingService trading = new TradingService(market, repository);
            TradingController controller = new TradingController(trading, market);

            MainFrame frame = new MainFrame(controller);
            controller.setView(frame);
            frame.setVisible(true);
            controller.start();
        });
    }

    /**
     * Uses the SQLite database (data/portfolio.db). The first time, data saved by an older version
     * in CSV files is imported into it. If the database cannot be opened, the app falls back to the
     * CSV files so that it still starts.
     */
    static PortfolioRepository createRepository() {
        CsvPortfolioRepository csv = new CsvPortfolioRepository(DATA_DIR);
        try {
            SqlitePortfolioRepository sqlite = new SqlitePortfolioRepository(DATA_DIR.resolve("portfolio.db"));
            if (!sqlite.hasAccount()) {
                PersistedState old = csv.load();
                if (old != null) {
                    sqlite.save(old);
                    LOG.info("Imported the old CSV data into the SQLite database.");
                }
            }
            return sqlite;
        } catch (DataAccessException ex) {
            LOG.warning("SQLite is not available, using CSV files instead: " + ex.getMessage());
            return csv;
        }
    }
}
