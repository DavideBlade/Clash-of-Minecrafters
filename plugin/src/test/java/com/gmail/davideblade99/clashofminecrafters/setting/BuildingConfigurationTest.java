package com.gmail.davideblade99.clashofminecrafters.setting;

import com.gmail.davideblade99.clashofminecrafters.TestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests how the levels of the buildings are loaded from config.yml, on a MockBukkit server.
 *
 * @since 4.0
 */
final class BuildingConfigurationTest {

    /**
     * Level of the gold extractor that a test makes invalid; the default config.yml has levels above it
     *
     * @since 4.0
     */
    private static final int INVALID_LEVEL = 4;

    /**
     * Server of the test
     *
     * @since 4.0
     */
    private ServerMock server;

    /**
     * Starts a server, without the plugin: each test loads it with the {@code config.yml} it needs
     *
     * @since 4.0
     */
    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);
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
     * Checks that with the default {@code config.yml} every building is enabled and the gold extractor has every level
     * of the file
     *
     * @since 4.0
     */
    @Test
    @DisplayName("With the default config.yml every building is enabled with all its levels")
    void defaultConfig() {
        final Settings settings = TestSupport.loadPlugin(server).getConfig();
        final int goldLevels = TestSupport.defaultConfig().getConfigurationSection("Gold extractors").getKeys(false).size();

        assertTrue(settings.isTownHallEnabled(), "Town hall");
        assertTrue(settings.isGoldExtractorEnabled(), "Gold extractor");
        assertTrue(settings.isElixirExtractorEnabled(), "Elixir extractor");
        assertTrue(settings.isArcherTowerEnabled(), "Archer tower");
        assertEquals(goldLevels, settings.getMaxGoldExtractorLevel());
    }

    /**
     * Checks that deleting the section of one building disables that building and no other
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Deleting the section of a building disables only that building")
    void deletedSectionDisablesBuilding() {
        final Settings settings = TestSupport.loadPlugin(server, config -> config.set("Gold extractors", null)).getConfig();

        assertFalse(settings.isGoldExtractorEnabled(), "Gold extractor still enabled");
        assertTrue(settings.isElixirExtractorEnabled(), "Elixir extractor disabled too");
        assertTrue(settings.anyBuildingEnabled());
    }

    /**
     * Checks that the levels of a building are loaded only up to the one before the first invalid level
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Loading of the levels stops at the first invalid one")
    void invalidLevelStopsLoading() {
        final Settings settings = TestSupport.loadPlugin(server, config -> config.set("Gold extractors." + INVALID_LEVEL + ".Production", -5)).getConfig();

        assertEquals(INVALID_LEVEL - 1, settings.getMaxGoldExtractorLevel());
    }

    /**
     * Checks that with the section of every building deleted no building is enabled
     *
     * @since 4.0
     */
    @Test
    @DisplayName("With every building section deleted no building is enabled")
    void allSectionsDeleted() {
        final Settings settings = TestSupport.loadPlugin(server, config -> {
            config.set("Town halls", null);
            config.set("Gold extractors", null);
            config.set("Elixir extractors", null);
            config.set("Archer towers", null);
        }).getConfig();

        assertFalse(settings.anyBuildingEnabled());
    }
}
