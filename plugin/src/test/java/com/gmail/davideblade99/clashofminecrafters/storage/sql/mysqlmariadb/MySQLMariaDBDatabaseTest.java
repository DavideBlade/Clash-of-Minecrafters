package com.gmail.davideblade99.clashofminecrafters.storage.sql.mysqlmariadb;

import com.gmail.davideblade99.clashofminecrafters.CoM;
import com.gmail.davideblade99.clashofminecrafters.TestSupport;
import com.gmail.davideblade99.clashofminecrafters.handler.ClanHandler;
import com.gmail.davideblade99.clashofminecrafters.handler.VillageHandler;
import com.gmail.davideblade99.clashofminecrafters.player.User;
import com.gmail.davideblade99.clashofminecrafters.player.currency.Currencies;
import com.gmail.davideblade99.clashofminecrafters.storage.type.bean.UserDatabaseType;
import com.gmail.davideblade99.clashofminecrafters.util.geometric.Area;
import com.gmail.davideblade99.clashofminecrafters.util.geometric.Vector;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests {@link MySQLMariaDBDatabase} on a real database, reached with the default settings in config.yml.
 * <p>
 * The tests are skipped without the Maven {@code mysql-driver.version} property, which activates the
 * {@code database-tests} profile: the profile adds the MySQL driver to the classpath.
 *
 * @since 4.1
 */
@EnabledIfSystemProperty(named = "mysql-driver.version", matches = ".+", disabledReason = "Needs a database and the MySQL driver to run these tests")
final class MySQLMariaDBDatabaseTest {

    /**
     * Server of the test
     *
     * @since 4.1
     */
    private ServerMock server;

    /**
     * Plugin running on {@link #server}, which stores the players in MySQL/MariaDB
     *
     * @since 4.1
     */
    private CoM plugin;

    /**
     * Empties the database, then starts {@link #server} with {@link #plugin}
     *
     * @throws SQLException If the database cannot be reached or emptied
     *
     * @since 4.1
     */
    @BeforeEach
    void setUp() throws SQLException {
        final YamlConfiguration config = TestSupport.defaultConfig();
        final String database = config.getString("Database.Database name");
        final String url = "jdbc:mysql://" + config.getString("Database.Host") + ":" + config.getInt("Database.Port") + "/";
        try (Connection connection = DriverManager.getConnection(url, config.getString("Database.Username"), config.getString("Database.Password"));
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("DROP DATABASE IF EXISTS `" + database + "`");
            statement.executeUpdate("CREATE DATABASE `" + database + "`");
        }

        start();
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
     * Starts {@link #server} with {@link #plugin} and checks that the plugin is enabled, since it disables itself when it
     * cannot use the database
     *
     * @since 4.1
     */
    private void start() {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);
        plugin = TestSupport.loadPlugin(server, config -> config.set("Player storage", "MySQL"));
        assertTrue(plugin.isEnabled(), "The plugin cannot use the database");
    }

    /**
     * Checks that the data of a player stored in the database is the same as the data that the plugin keeps in memory
     *
     * @param player Player whose data is compared
     *
     * @since 4.1
     */
    private void assertStored(final PlayerMock player) {
        final User user = plugin.getUser(player);
        final UserDatabaseType stored = plugin.getDatabase().fetchUser(player.getUniqueId());

        assertNotNull(stored, "The player is not in the database");
        assertEquals(user.getGold(), stored.balance.getGold(), "Gold");
        assertEquals(user.getElixir(), stored.balance.getElixir(), "Elixir");
        assertEquals(user.getGems(), stored.balance.getGems(), "Gems");
        assertEquals(user.getTrophies(), stored.trophies, "Trophies");
        assertEquals(user.getClanName(), stored.clanName, "Clan");
        assertEquals(user.getTownHallLevel(), stored.townHallLevel, "Level of the town hall");
        // The database stores the time without fractions of a second
        assertEquals(user.getCollectionTime() == null ? null : user.getCollectionTime().truncatedTo(ChronoUnit.SECONDS), stored.collectionTime, "Collection time");
    }

    /**
     * Checks that a stored building has the same level and corners as the one that the plugin keeps in memory
     *
     * @param expectedLevel Level of the building in memory
     * @param expectedArea  Area of the building in memory
     * @param level         Level of the stored building
     * @param area          Area of the stored building
     *
     * @since 4.1
     */
    private static void assertBuilding(final int expectedLevel, final Area expectedArea, final int level, final Area area) {
        assertEquals(expectedLevel, level, "Level");
        assertEquals(expectedArea.getMinCorner(), area.getMinCorner(), "Corner with the lowest coordinates");
        assertEquals(expectedArea.getMaxCorner(), area.getMaxCorner(), "Corner with the highest coordinates");
    }

    /**
     * Checks that the plugin starts without issues when its table already exists in the database
     *
     * @since 4.1
     */
    @Test
    @DisplayName("The plugin starts with a table that already exists")
    void startsWithExistingTable() {
        MockBukkit.unmock();

        assertDoesNotThrow(this::start);
    }

    /**
     * Checks that a player who joins for the first time is stored in the database
     *
     * @since 4.1
     */
    @Test
    @DisplayName("A new player is stored")
    void storesNewPlayer() {
        assertStored(TestSupport.addPlayer(server, "Alice"));
    }

    /**
     * Checks that every change to a player already stored replaces the old data
     *
     * @since 4.1
     */
    @Test
    @DisplayName("The changes to a stored player are stored")
    void updatesPlayer() {
        final PlayerMock player = TestSupport.addPlayer(server, "Alice");
        final User user = plugin.getUser(player);
        TestSupport.giveVillage(server, user);

        user.setTownHallLevel(user.getTownHallLevel() + 1);
        user.addBalance(1, Currencies.GOLD);
        user.addBalance(2, Currencies.ELIXIR);
        user.addBalance(3, Currencies.GEMS);
        user.addTrophies(4);
        user.setClanName("Clan of Alice");
        // The farthest coordinates of the world of villages are the longest texts to store
        final Vector far = new Vector(-VillageHandler.MIN_X, 64, -VillageHandler.MIN_Z);
        final Vector near = new Vector(-VillageHandler.MIN_X + 4, 68, -VillageHandler.MIN_Z + 4);
        user.newGoldExtractor(far, near);
        user.newElixirExtractor(far, near);
        user.newArcherTower(far, near);

        assertStored(player);
        final UserDatabaseType stored = plugin.getDatabase().fetchUser(player.getUniqueId());
        assertBuilding(user.getGoldExtractor().getLevel(), user.getGoldExtractor().getBuildingArea(), stored.goldExtractor.getLevel(), stored.goldExtractor.getBuildingArea());
        assertBuilding(user.getElixirExtractor().getLevel(), user.getElixirExtractor().getBuildingArea(), stored.elixirExtractor.getLevel(), stored.elixirExtractor.getBuildingArea());
        assertBuilding(user.getArcherTower().getLevel(), user.getArcherTower().getBuildingArea(), stored.archerTower.getLevel(), stored.archerTower.getBuildingArea());
        assertEquals(user.getArcherTower().getArcherPos(), stored.archerTower.getArcherPos(), "Position of the archer");
        assertEquals(user.getVillage().getSpawn(), stored.island.getSpawn(), "Spawn point of the village");
        assertEquals(user.getVillage().origin, stored.island.origin, "Origin of the village");
        assertEquals(user.getVillage().size, stored.island.size, "Size of the village");
        assertEquals(user.getVillage().expansions, stored.island.expansions, "Expansions of the village");
    }

    /**
     * Returns names of clans that contain SQL injections. None exceeds {@link ClanHandler#MAX_NAME_LENGTH} characters: the
     * database could refuse a longer one because of its length, without testing the SQL injection.
     *
     * @return The names within the maximum length
     *
     * @since 4.1
     */
    private static List<String> clanNamesWithSQL() {
        final List<String> clanNames = List.of("x', `Gold` = '1000", "x' OR '1'='1", "'; DROP TABLE `Players`; -- ", "\\' -- ", "\"");
        for (String clanName : clanNames)
            assertTrue(clanName.length() <= ClanHandler.MAX_NAME_LENGTH, "Too long for the name of a clan: " + clanName);

        return clanNames;
    }

    /**
     * Checks that a clan name containing SQL is stored as it is and changes no other data (SQL injection is prevented)
     *
     * @param clanName Name of the clan
     *
     * @since 4.1
     */
    @ParameterizedTest
    @MethodSource("clanNamesWithSQL")
    @DisplayName("SQL in the name of a clan is not executed when the player is stored")
    void storesClanNameWithSQL(final String clanName) {
        final PlayerMock alice = TestSupport.addPlayer(server, "Alice");
        final PlayerMock bob = TestSupport.addPlayer(server, "Bob");

        plugin.getUser(alice).setClanName(clanName);

        assertStored(alice);
        assertStored(bob);
    }
}
