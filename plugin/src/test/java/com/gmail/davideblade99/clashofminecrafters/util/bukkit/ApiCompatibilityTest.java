package com.gmail.davideblade99.clashofminecrafters.util.bukkit;

import org.bukkit.GameRules;
import org.bukkit.block.banner.PatternType;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.lang.reflect.Field;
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
     * Stops {@link #server}, so that the next test starts from scratch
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

    /**
     * Checks that game rules, renamed or not, are found in {@code org.bukkit.GameRules}, whose constants Paper does not
     * deprecate
     *
     * @since 4.0
     */
    @Test
    @DisplayName("On Paper the game rules are found in GameRules")
    void findsPaperGameRules() {
        for (String[] names : new String[][]{{"ADVANCE_TIME", "DO_DAYLIGHT_CYCLE"}, {"KEEP_INVENTORY"}}) {
            final Field constant = ApiCompatibility.findGameRule(names);
            assertNotNull(constant, names[0]);
            assertEquals(GameRules.class, constant.getDeclaringClass(), names[0]);
        }
    }
}
