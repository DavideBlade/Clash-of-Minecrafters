package com.gmail.davideblade99.clashofminecrafters.util.bukkit;

import org.bukkit.GameRule;
import org.bukkit.block.banner.PatternType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests {@link ApiCompatibility} on the Spigot API the plugin is compiled against ({@code spigot-api.version}), without
 * a server. The tests run in their own Surefire execution, {@code oldest-api} in the pom of the plugin.
 *
 * @since 4.0
 */
final class ApiCompatibilityOldestApiTest {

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
     * Checks that a game rule renamed in Minecraft 1.21.11 is found by its old name in {@link GameRule}
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Renamed game rules are found by their old name")
    void findsOldGameRuleNames() throws NoSuchFieldException {
        assertEquals(GameRule.class.getField("DO_DAYLIGHT_CYCLE"), ApiCompatibility.findGameRule("ADVANCE_TIME", "DO_DAYLIGHT_CYCLE"));
    }
}
