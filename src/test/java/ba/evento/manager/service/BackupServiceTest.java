package ba.evento.manager.service;

import ba.evento.manager.util.Database;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackupServiceTest {

    @Test
    void quoteEscapesApostropheAndBackslash() {
        assertEquals("'O''Neill'", BackupService.quote("O'Neill"));
        assertEquals("'C:\\\\temp'", BackupService.quote("C:\\temp"));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "EVENTO_DB_URL", matches = ".+")
    void backupContainsInsertStatements(@TempDir Path dir) throws Exception {
        Database.initialize();
        Path file = dir.resolve("backup.sql");

        new BackupService().backupTo(file);

        String sql = Files.readString(file);
        assertTrue(sql.contains("INSERT INTO users"));
        assertTrue(sql.contains("INSERT INTO cities"));
    }
}