package com.gmail.davideblade99.clashofminecrafters.command;

import com.gmail.davideblade99.clashofminecrafters.CoM;
import com.gmail.davideblade99.clashofminecrafters.TestSupport;
import com.gmail.davideblade99.clashofminecrafters.handler.ClanHandler;
import com.gmail.davideblade99.clashofminecrafters.player.Clan;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the clans and the /clan command, on a MockBukkit server.
 *
 * @since 4.0
 */
final class ClanCommandTest {

    /**
     * Maximum number of players per clan used for the tests
     *
     * @since 4.0
     */
    private static final int MAX_PLAYERS = 15;

    /**
     * Mock server of the test
     *
     * @since 4.0
     */
    private ServerMock server;

    /**
     * CoM started on the mock server
     *
     * @since 4.0
     */
    private CoM plugin;

    /**
     * Player who creates the clan and owns it
     *
     * @since 4.0
     */
    private PlayerMock owner;

    /**
     * Player who joins and leaves the clan of {@link #owner}
     *
     * @since 4.0
     */
    private PlayerMock player;

    /**
     * Starts a mock server with the world and the plugins that CoM needs
     *
     * @since 4.0
     */
    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);
    }

    /**
     * Stops the mock server and the plugin
     *
     * @since 4.0
     */
    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /**
     * Starts the plugin with a custom maximum number of players per clan (e.g. {@link #MAX_PLAYERS}), and adds two
     * operators to the server
     *
     * @param maxPlayersPerClan Maximum number of players per clan
     *
     * @since 4.0
     */
    private void start(final int maxPlayersPerClan) {
        plugin = TestSupport.loadPlugin(server, config -> config.set("Max players per clan", maxPlayersPerClan));
        owner = TestSupport.addPlayer(server, "Alice");
        player = TestSupport.addPlayer(server, "Bob");
        owner.setOp(true);
        player.setOp(true);
    }

    /**
     * Reads the clan that CoM has recorded for the player
     *
     * @param player Player whose clan is read
     *
     * @return The name of the clan of the player, or {@code null} if the player is in none
     *
     * @since 4.0
     */
    private String clanOf(final PlayerMock player) {
        return plugin.getUser(player).getClanName();
    }

    /**
     * Checks that {@code /clan create} registers the clan under its name and makes the player its owner and a member
     * of it
     *
     * @since 4.0
     */
    @Test
    @DisplayName("/clan create creates the clan and puts its owner in it")
    void create() {
        start(MAX_PLAYERS);

        owner.performCommand("clan create Knights");

        assertEquals("Knights", clanOf(owner));
        final Clan clan = plugin.getClanHandler().getClanByName("knights");
        assertNotNull(clan, "The clan is not registered (names are case-insensitive)");
        assertTrue(clan.isOwner(owner.getUniqueId()));
    }

    /**
     * Checks that {@code /clan create} refuses a name that contains a dot or is longer than
     * {@link ClanHandler#MAX_NAME_LENGTH} characters, and accepts a name of that length
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Clan names cannot contain dots or be too long")
    void invalidNames() {
        start(MAX_PLAYERS);

        owner.performCommand("clan create The.Knights");
        assertNull(clanOf(owner), "Clan with a dot created");

        owner.performCommand("clan create " + "K".repeat(ClanHandler.MAX_NAME_LENGTH + 1));
        assertNull(clanOf(owner), "Clan with a name too long created");

        owner.performCommand("clan create " + "K".repeat(ClanHandler.MAX_NAME_LENGTH));
        assertEquals("K".repeat(ClanHandler.MAX_NAME_LENGTH), clanOf(owner), "Clan with the longest name not created");
    }

    /**
     * Checks that {@code /clan join} adds the player to the clan, which then has two members
     *
     * @since 4.0
     */
    @Test
    @DisplayName("/clan join puts the player in the clan")
    void join() {
        start(MAX_PLAYERS);
        owner.performCommand("clan create Knights");

        player.performCommand("clan join Knights");

        assertEquals("Knights", clanOf(player));
        assertEquals(2, plugin.getClanHandler().getClanByName("Knights").getMembers().size());
    }

    /**
     * Checks that a player who is not an operator, but has {@code com.command.clan.join}, can join a clan
     *
     * @since 4.0
     */
    @Test
    @DisplayName("/clan join works with com.command.clan.join, without being an operator")
    void joinWithPermission() {
        start(MAX_PLAYERS);
        owner.performCommand("clan create Knights");
        player.setOp(false);
        player.addAttachment(plugin, "com.command.clan.join", true);

        player.performCommand("clan join Knights");

        assertEquals("Knights", clanOf(player));
    }

    /**
     * Checks that a player cannot join a clan that already has the maximum number of players
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Nobody can join a full clan")
    void fullClan() {
        start(1);
        owner.performCommand("clan create Knights");

        player.performCommand("clan join Knights");

        assertNull(clanOf(player));
    }

    /**
     * Checks that {@code /clan leave} removes a member from the clan, which keeps its other members
     *
     * @since 4.0
     */
    @Test
    @DisplayName("A member who leaves is no longer in the clan")
    void memberLeaves() {
        start(MAX_PLAYERS);
        owner.performCommand("clan create Knights");
        player.performCommand("clan join Knights");

        player.performCommand("clan leave");

        assertNull(clanOf(player));
        assertEquals(1, plugin.getClanHandler().getClanByName("Knights").getMembers().size());
    }

    /**
     * Checks that when the owner leaves with {@code /clan leave} the clan is deleted, and neither the owner nor the
     * other members are in it any more
     *
     * @since 4.0
     */
    @Test
    @DisplayName("When the owner leaves, the clan is deleted")
    void ownerLeaves() {
        start(MAX_PLAYERS);
        owner.performCommand("clan create Knights");
        player.performCommand("clan join Knights");

        owner.performCommand("clan leave");

        assertNull(plugin.getClanHandler().getClanByName("Knights"), "The clan still exists");
        assertNull(clanOf(owner), "The owner is still in the clan");
        assertNull(clanOf(player), "The member is still in the clan");
    }
}
