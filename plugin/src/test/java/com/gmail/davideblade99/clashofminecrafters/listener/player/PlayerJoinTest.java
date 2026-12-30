package com.gmail.davideblade99.clashofminecrafters.listener.player;

import com.gmail.davideblade99.clashofminecrafters.TestSupport;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests what the plugin does when a player joins, on a MockBukkit server.
 *
 * @since 4.0
 */
final class PlayerJoinTest {

    /**
     * X of the default spawn that the tests set in config.yml, in the main world
     *
     * @since 4.0
     */
    private static final double SPAWN_X = 10.5;

    /**
     * Y of the default spawn that the tests set in config.yml
     *
     * @since 4.0
     */
    private static final int SPAWN_Y = 80;

    /**
     * Z of the default spawn that the tests set in config.yml
     *
     * @since 4.0
     */
    private static final double SPAWN_Z = -3.5;

    /**
     * Default spawn that the tests set in config.yml, in its format {@code "<world>, <x>, <y>, <z>"}
     *
     * @since 4.0
     */
    private static final String SPAWN = "world, " + SPAWN_X + ", " + SPAWN_Y + ", " + SPAWN_Z;

    /**
     * Server of the test
     *
     * @since 4.0
     */
    private ServerMock server;

    /**
     * Starts a server, without the plugin: each test loads it with the config.yml it needs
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
     * Checks that a player who joins is teleported to the default spawn set in config.yml
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Players who join are teleported to the spawn of config.yml")
    void teleportedToSpawn() {
        TestSupport.loadPlugin(server, config -> config.set("Default spawn.Location", SPAWN));

        final PlayerMock player = TestSupport.addPlayer(server, "Alice");

        final Location location = player.getLocation();
        assertEquals("world", location.getWorld().getName());
        assertEquals(SPAWN_X, location.getX());
        assertEquals(SPAWN_Y, location.getY());
        assertEquals(SPAWN_Z, location.getZ());
    }

    /**
     * Checks that a player who joins is not teleported to the default spawn when {@code Default spawn.On join} is
     * {@code false}
     *
     * @since 4.0
     */
    @Test
    @DisplayName("With \"On join: false\" players stay where they are")
    void notTeleportedWhenDisabled() {
        TestSupport.loadPlugin(server, config -> {
            config.set("Default spawn.On join", false);
            config.set("Default spawn.Location", SPAWN);
        });

        final PlayerMock player = TestSupport.addPlayer(server, "Alice");

        final Location location = player.getLocation();
        final Location worldSpawn = location.getWorld().getSpawnLocation();
        assertEquals(worldSpawn.getX(), location.getX(), "Moved from the spawn of the world");
        assertEquals(worldSpawn.getY(), location.getY(), "Moved from the spawn of the world");
        assertEquals(worldSpawn.getZ(), location.getZ(), "Moved from the spawn of the world");
    }
}
