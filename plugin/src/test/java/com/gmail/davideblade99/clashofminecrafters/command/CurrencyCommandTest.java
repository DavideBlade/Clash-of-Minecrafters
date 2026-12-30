package com.gmail.davideblade99.clashofminecrafters.command;

import com.gmail.davideblade99.clashofminecrafters.CoM;
import com.gmail.davideblade99.clashofminecrafters.TestSupport;
import com.gmail.davideblade99.clashofminecrafters.player.User;
import com.gmail.davideblade99.clashofminecrafters.setting.Settings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the currencies of the players and the commands that change them, on a MockBukkit server with file storage.
 *
 * @since 4.0
 */
final class CurrencyCommandTest {

    /**
     * Amount of currency that the tests add with {@code /add}
     *
     * @since 4.0
     */
    private static final int AMOUNT = 10;

    /**
     * Server of the test
     *
     * @since 4.0
     */
    private ServerMock server;

    /**
     * Plugin running on {@link #server}
     *
     * @since 4.0
     */
    private CoM plugin;

    /**
     * Player of the test
     *
     * @since 4.0
     */
    private PlayerMock player;

    /**
     * Starts a server with the plugin and a player
     *
     * @since 4.0
     */
    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);
        plugin = TestSupport.loadPlugin(server);
        player = TestSupport.addPlayer(server, "Alice");
    }

    /**
     * Stops {@link #server}, so that the next test starts from scratch
     *
     * @since 4.0
     */
    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /**
     * Gets the plugin's data of a player
     *
     * @param player Player whose data is wanted
     *
     * @return The {@link User} of {@code player}
     *
     * @since 4.0
     */
    private User user(final PlayerMock player) {
        return plugin.getUser(player);
    }

    /**
     * Checks that a new player has the starting balance of gold, elixir and gems set in config.yml
     *
     * @since 4.0
     */
    @Test
    @DisplayName("New players get the starting balance of config.yml")
    void startingBalance() {
        final Settings settings = plugin.getConfig();
        final User user = user(player);

        assertEquals(settings.getStartingGold(), user.getGold(), "Gold");
        assertEquals(settings.getStartingElixir(), user.getElixir(), "Elixir");
        assertEquals(settings.getStartingGems(), user.getGems(), "Gems");
    }

    /**
     * Checks that {@code /add} adds the currency to the balance of a player who has permission
     *
     * @since 4.0
     */
    @Test
    @DisplayName("/add gives currency to a player with permission")
    void addWithPermission() {
        player.setOp(true);
        final int gold = user(player).getGold();

        player.performCommand("add " + AMOUNT + " gold");

        assertEquals(gold + AMOUNT, user(player).getGold());
    }

    /**
     * Checks that {@code /add} leaves the balance unchanged for a player without permission
     *
     * @since 4.0
     */
    @Test
    @DisplayName("/add without permission changes nothing")
    void addWithoutPermission() {
        final int gold = user(player).getGold();

        player.performCommand("add " + AMOUNT + " gold");

        assertEquals(gold, user(player).getGold());
    }

    /**
     * Checks that {@code /take} stops at zero when asked to take more than the balance
     *
     * @since 4.0
     */
    @Test
    @DisplayName("/take never takes a balance below zero")
    void takeStopsAtZero() {
        player.setOp(true);

        player.performCommand("take " + (user(player).getGems() + 1) + " gems");

        assertEquals(0, user(player).getGems());
    }

    /**
     * Checks that {@code /add} stops at {@link Integer#MAX_VALUE}, the highest balance a currency can have
     *
     * @since 4.0
     */
    @Test
    @DisplayName("/add stops at the highest balance")
    void addStopsAtLimit() {
        player.setOp(true);

        player.performCommand("add " + Integer.MAX_VALUE + " elixir");

        assertEquals(Integer.MAX_VALUE, user(player).getElixir());
    }

    /**
     * Checks that {@code /add} gives currency to another player only with {@code com.command.add.other}, on top of
     * {@code com.command.add}
     *
     * @since 4.0
     */
    @Test
    @DisplayName("/add for another player needs com.command.add.other")
    void addToOthersNeedsPermission() {
        final PlayerMock target = TestSupport.addPlayer(server, "Bob");
        final int gems = user(target).getGems();
        player.addAttachment(plugin, "com.command.add", true);

        player.performCommand("add " + AMOUNT + " gems Bob");
        assertEquals(gems, user(target).getGems(), "Added without com.command.add.other");

        player.addAttachment(plugin, "com.command.add.other", true);
        player.performCommand("add " + AMOUNT + " gems Bob");
        assertEquals(gems + AMOUNT, user(target).getGems(), "Not added with com.command.add.other");
    }

    /**
     * Checks that a balance is still there after the plugin is disabled and enabled again
     *
     * @since 4.0
     */
    @Test
    @DisplayName("The balance is kept after a restart (file storage)")
    void balanceSurvivesRestart() {
        player.setOp(true);
        final int gold = user(player).getGold() + AMOUNT;
        player.performCommand("add " + AMOUNT + " gold");

        server.getPluginManager().disablePlugin(plugin);
        server.getPluginManager().enablePlugin(plugin);

        assertTrue(plugin.isEnabled(), "The plugin did not start again");
        assertEquals(gold, user(player).getGold());
    }
}
