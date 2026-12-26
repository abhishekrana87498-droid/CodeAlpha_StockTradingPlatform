package com.codealpha.stocktrading.dao;

import com.codealpha.stocktrading.exception.DataAccessException;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/** Small helper for crash-safe CSV file writing and reading. */
final class CsvFiles {

    private CsvFiles() {
    }

    /**
     * Writes all lines to a temporary file first and then moves it over the real file,
     * so a crash or power cut can never leave a half-written file behind.
     */
    static void writeAtomic(Path target, List<String> lines) {
        Path temp = null;
        try {
            Path directory = target.toAbsolutePath().getParent();
            Files.createDirectories(directory);
            temp = Files.createTempFile(directory, "tmp-", ".part");
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                for (String line : lines) {
                    writer.write(line);
                    writer.newLine();
                }
            }
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new DataAccessException("Could not save data file:\n" + target.toAbsolutePath(), ex);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);   // no-op after a successful move
                } catch (IOException ignored) {
                    // best effort cleanup
                }
            }
        }
    }

    /** Reads all lines; a missing file counts as empty. */
    static List<String> readLines(Path file) {
        if (!Files.exists(file)) {
            return List.of();
        }
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new DataAccessException("Could not read data file:\n" + file.toAbsolutePath(), ex);
        }
    }
}
