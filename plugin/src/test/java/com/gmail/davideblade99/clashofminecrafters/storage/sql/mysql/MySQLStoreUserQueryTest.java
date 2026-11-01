package com.gmail.davideblade99.clashofminecrafters.storage.sql.mysql;

import com.gmail.davideblade99.clashofminecrafters.CoM;
import com.gmail.davideblade99.clashofminecrafters.TestSupport;
import com.gmail.davideblade99.clashofminecrafters.player.User;
import com.gmail.davideblade99.clashofminecrafters.storage.Columns;
import com.gmail.davideblade99.clashofminecrafters.util.geometric.Area;
import com.gmail.davideblade99.clashofminecrafters.util.geometric.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the text of the query with which {@link MySQLDatabase} saves a player, without running it on a database
 *
 * @since 4.1
 */
final class MySQLStoreUserQueryTest {

    /**
     * Player of the test
     *
     * @since 4.1
     */
    private PlayerMock player;

    /**
     * Data that the plugin keeps about {@link #player} (e.g., balance and buildings), which the query saves
     *
     * @since 4.1
     */
    private User user;

    /**
     * Starts a server with the plugin and adds {@link #player} to it
     *
     * @since 4.1
     */
    @BeforeEach
    void setUp() {
        final ServerMock server = MockBukkit.mock();
        TestSupport.prepareServer(server);
        final CoM plugin = TestSupport.loadPlugin(server);
        player = TestSupport.addPlayer(server, "Alice");
        user = plugin.getUser(player);
    }

    /**
     * Stops the server, so that the next test starts from scratch
     *
     * @since 4.1
     */
    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /**
     * Checks that the query inserts the corners of a building in their columns
     *
     * @param query           Text of the query
     * @param minCornerColumn Name of the column of the corner with the lowest coordinates
     * @param maxCornerColumn Name of the column of the corner with the highest coordinates
     * @param building        Area of the building
     *
     * @since 4.1
     */
    private static void assertCornersInserted(final String query, final String minCornerColumn, final String maxCornerColumn, final Area building) {
        assertTrue(query.contains("`" + minCornerColumn + "`, `" + maxCornerColumn + "`"), minCornerColumn + " and " + maxCornerColumn + " are not inserted: " + query);
        assertTrue(query.contains("'" + building.getMinCorner() + "', '" + building.getMaxCorner() + "'"), "The corners of " + building + " are not inserted: " + query);
    }

    /**
     * Checks that the query saves the corners of every building of the player
     *
     * @since 4.1
     */
    @Test
    @DisplayName("The corners of the buildings are saved")
    void savesCorners() {
        user.newGoldExtractor(new Vector(0, 64, 0), new Vector(4, 68, -4));
        user.newElixirExtractor(new Vector(10, 64, 0), new Vector(14, 68, -4));
        user.newArcherTower(new Vector(20, 64, 0), new Vector(24, 68, -4));

        final String query = MySQLDatabase.storeUserQuery(player.getUniqueId(), user).toQuery();

        assertCornersInserted(query, Columns.GOLD_EXTRACTOR_MIN_CORNER, Columns.GOLD_EXTRACTOR_MAX_CORNER, user.getGoldExtractor().getBuildingArea());
        assertCornersInserted(query, Columns.ELIXIR_EXTRACTOR_MIN_CORNER, Columns.ELIXIR_EXTRACTOR_MAX_CORNER, user.getElixirExtractor().getBuildingArea());
        assertCornersInserted(query, Columns.ARCHER_TOWER_MIN_CORNER, Columns.ARCHER_TOWER_MAX_CORNER, user.getArcherTower().getBuildingArea());
    }

    /**
     * Checks that, for a player who already has a row in the table, the query updates every column that it inserts
     *
     * @since 4.1
     */
    @Test
    @DisplayName("Every inserted column is updated for a player already in the table")
    void updatesEveryInsertedColumn() {
        final String query = MySQLDatabase.storeUserQuery(player.getUniqueId(), user).toQuery();
        final String insertedColumns = query.substring(query.indexOf('(') + 1, query.indexOf(')'));
        final String update = query.substring(query.indexOf(" ON DUPLICATE KEY UPDATE "));

        for (String column : insertedColumns.split(", "))
            assertTrue(update.contains(column + " = VALUES(" + column + ")"), column + " is not updated: " + query);
    }

    /**
     * Checks that the name of the clan, which the players choose (unsafe input), is a parametric value of the query and
     * not part of its text
     *
     * @since 4.1
     */
    @Test
    @DisplayName("The name of the clan is a parametric value of the query")
    void clanNameIsParameter() {
        final String clanName = "x', `Gold` = '1000";
        user.setClanName(clanName);

        final String query = MySQLDatabase.storeUserQuery(player.getUniqueId(), user).toQuery();

        assertFalse(query.contains(clanName), "The name of the clan is in the text of the query: " + query);
        assertEquals(1, query.chars().filter(character -> character == '?').count(), "Number of parameters: " + query);
    }
}
