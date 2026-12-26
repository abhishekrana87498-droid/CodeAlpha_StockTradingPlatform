package com.codealpha.stocktrading.dao;

import com.codealpha.stocktrading.exception.DataAccessException;
import com.codealpha.stocktrading.model.PersistedState;

import java.util.Set;

/**
 * Storage contract. The services only know this interface, so CSV files can later be
 * replaced by a database without touching the rest of the application.
 */
public interface PortfolioRepository {

    /** @return the stored state, or {@code null} when nothing has been saved yet */
    PersistedState load() throws DataAccessException;

    void save(PersistedState state) throws DataAccessException;

    /** Symbols the user starred in the Watchlist page (empty when the storage does not support it). */
    default Set<String> loadWatchlist() throws DataAccessException {
        return Set.of();
    }

    default void saveWatchlist(Set<String> symbols) throws DataAccessException {
        // storage without watchlist support simply ignores it
    }

    /** Human readable storage location, shown in the status bar. */
    String getLocation();
}
