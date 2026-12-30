package com.gmail.davideblade99.clashofminecrafters.player;

import com.gmail.davideblade99.clashofminecrafters.CoM;
import com.gmail.davideblade99.clashofminecrafters.TestSupport;
import com.gmail.davideblade99.clashofminecrafters.message.MessageKey;
import com.gmail.davideblade99.clashofminecrafters.message.Messages;
import com.gmail.davideblade99.clashofminecrafters.util.bukkit.ColorUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the trophies of the players, on a MockBukkit server.
 *
 * @since 4.0
 */
final class TrophiesTest {

    /**
     * Server of the test
     *
     * @since 4.0
     */
    private ServerMock server;

    /**
     * Player of the test
     *
     * @since 4.0
     */
    private PlayerMock player;

    /**
     * {@link User} of {@link #player}
     *
     * @since 4.0
     */
    private User user;

    /**
     * Starts a server with the plugin and a player
     *
     * @since 4.0
     */
    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);
        final CoM plugin = TestSupport.loadPlugin(server);
        player = TestSupport.addPlayer(server, "Alice");
        user = plugin.getUser(player);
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
     * Checks that a new player has no trophies
     *
     * @since 4.0
     */
    @Test
    @DisplayName("New players have no trophies")
    void startAtZero() {
        assertEquals(0, user.getTrophies());
    }

    /**
     * Checks that trophies stop at {@link Integer#MAX_VALUE} instead of overflowing
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Trophies stop at the highest number")
    void upperLimit() {
        user.addTrophies(Integer.MAX_VALUE);
        user.addTrophies(10);

        assertEquals(Integer.MAX_VALUE, user.getTrophies());
    }

    /**
     * Checks that removing more trophies than a player has leaves zero
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Trophies never go below zero")
    void lowerLimit() {
        final int trophies = 5;
        user.addTrophies(trophies);
        user.removeTrophies(trophies + 1);

        assertEquals(0, user.getTrophies());
    }

    /**
     * Checks that {@code /trophies} tells the player how many trophies the player has
     *
     * @since 4.0
     */
    @Test
    @DisplayName("/trophies tells how many trophies the player has")
    void trophiesCommand() {
        final int trophies = 7;
        user.addTrophies(trophies);
        player.setOp(true);
        while (player.nextMessage() != null) ; // Messages sent so far

        player.performCommand("trophies");

        final String message = player.nextMessage();
        assertNotNull(message, "No answer");
        final String expected = Messages.getMessage(MessageKey.SHOW_TROPHIES, String.valueOf(trophies));
        assertTrue(message.endsWith(ColorUtil.colour(expected)), "Unexpected message: " + message);
    }
}
