package com.gmail.davideblade99.clashofminecrafters.util.bukkit;

import org.bukkit.block.banner.PatternType;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests {@link ApiCompatibility} on a MockBukkit server (Paper API 1.21.11).
 *
 * @since 4.0
 */
final class ApiCompatibilityTest {

    /**
     * Server of the test
     *
     * @since 4.0
     */
    private ServerMock server;

    /**
     * Starts the server
     *
     * @since 4.0
     */
    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
    }

    /**
     * Stops the server, so that the next test starts from scratch
     *
     * @since 4.0
     */
    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /**
     * Checks that every member exists
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Every member of the APIs is found")
    void findsEveryMember() {
        assertEquals(List.of(), ApiCompatibility.findMissing());
    }

    /**
     * Checks that the top inventory of a player is the inventory the player opened
     *
     * @since 4.0
     */
    @Test
    @DisplayName("The top inventory is the one the player opened")
    void readsTopInventory() {
        final PlayerMock player = server.addPlayer();
        final Inventory chest = server.createInventory(null, 9);
        player.openInventory(chest);

        assertSame(chest, ApiCompatibility.getTopInventory(player));
    }

    /**
     * Checks that a pattern identifier gives its {@link PatternType} and that an unknown identifier gives none
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Banner patterns are found by their code")
    void findsPatternTypes() {
        assertEquals(PatternType.CURLY_BORDER, ApiCompatibility.getPatternType("cbo"));
        assertNull(ApiCompatibility.getPatternType("unknown"));
    }
}
