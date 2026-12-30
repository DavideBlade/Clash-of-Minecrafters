package com.gmail.davideblade99.clashofminecrafters.setting;

import com.gmail.davideblade99.clashofminecrafters.TestSupport;
import com.gmail.davideblade99.clashofminecrafters.storage.DatabaseType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests how the {@link DatabaseType storage} of the players' data is chosen from config.yml, on a MockBukkit server.
 *
 * @since 4.1
 */
final class StorageSettingTest {

    /**
     * Server of the test
     *
     * @since 4.1
     */
    private ServerMock server;

    /**
     * Starts a server, without the plugin: each test loads it with the {@code config.yml} it needs
     *
     * @since 4.1
     */
    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);
    }

    /**
     * Stops {@link #server}, so that the next test starts from scratch
     *
     * @since 4.1
     */
    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /**
     * Checks that the default {@code config.yml} needs no database
     *
     * @since 4.1
     */
    @Test
    @DisplayName("With the default config.yml the players are stored in YAML files")
    void defaultConfig() {
        assertEquals(DatabaseType.YAML, TestSupport.loadPlugin(server).getConfig().getDatabaseType());
    }

    /**
     * Checks that a storage that does not exist is reported in the console, naming the wrong value, and replaced with
     * YAML
     *
     * @since 4.1
     */
    @Test
    @DisplayName("An unknown storage is reported and replaced with YAML")
    void unknownStorage() {
        final String unknown = "no such storage";
        final Settings settings = TestSupport.loadPlugin(server, config -> config.set("Player storage", unknown)).getConfig();

        assertEquals(DatabaseType.YAML, settings.getDatabaseType());

        boolean reported = false;
        String message;
        while ((message = server.getConsoleSender().nextMessage()) != null)
            reported |= message.contains(unknown);
        assertTrue(reported, "The unknown storage is not reported");
    }

    /**
     * Checks that every storage is found by its name, whether written with uppercase or lowercase letters
     *
     * @since 4.1
     */
    @Test
    @DisplayName("The storages are found by name, ignoring uppercase and lowercase")
    void storageNames() {
        assertEquals(DatabaseType.YAML, DatabaseType.matchType("YAML"));
        assertEquals(DatabaseType.YAML, DatabaseType.matchType("yaml"));
        assertEquals(DatabaseType.MYSQL, DatabaseType.matchType("MySQL"));
        assertEquals(DatabaseType.MYSQL, DatabaseType.matchType("mysql"));
        assertEquals(DatabaseType.MARIADB, DatabaseType.matchType("MariaDB"));
        assertEquals(DatabaseType.MARIADB, DatabaseType.matchType("mariadb"));
    }
}
