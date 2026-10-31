package com.gmail.davideblade99.clashofminecrafters.listener.village;

import com.gmail.davideblade99.clashofminecrafters.CoM;
import com.gmail.davideblade99.clashofminecrafters.TestSupport;
import com.gmail.davideblade99.clashofminecrafters.handler.VillageHandler;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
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
 * Tests the protection of the world of villages, on a MockBukkit server.
 *
 * @since 4.0
 */
final class AntiGriefTest {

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
     * Player of the test, with no permission
     *
     * @since 4.0
     */
    private PlayerMock player;

    /**
     * World of villages
     *
     * @since 4.0
     */
    private World villages;

    /**
     * Starts a server with the plugin, a player and the world of villages
     *
     * @since 4.0
     */
    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);
        plugin = TestSupport.loadPlugin(server);
        player = TestSupport.addPlayer(server, "Alice");
        villages = server.getWorld(VillageHandler.VILLAGE_WORLD_NAME);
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
     * Puts a stone block at x = 0, y = 64, z = 0 of a world
     *
     * @param world World where the block is put
     *
     * @return The stone block
     *
     * @since 4.0
     */
    private Block stone(final World world) {
        final Block block = world.getBlockAt(0, 64, 0);
        block.setType(Material.STONE);
        return block;
    }

    /**
     * Makes {@link #player} break a block
     *
     * @param block Block to break
     *
     * @return {@code true} if the break was cancelled, {@code false} if it was allowed
     *
     * @since 4.0
     */
    private boolean breakCancelled(final Block block) {
        final BlockBreakEvent event = new BlockBreakEvent(block, player);
        server.getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    /**
     * Makes {@link #player} place a stone block at the position of a block
     *
     * @param block Block where the stone is placed
     *
     * @return {@code true} if the placement was cancelled, {@code false} if it was allowed
     *
     * @since 4.0
     */
    private boolean placeCancelled(final Block block) {
        final BlockPlaceEvent event = new BlockPlaceEvent(block, block.getState(), block.getRelative(BlockFace.DOWN),
                new ItemStack(Material.STONE), player, true, EquipmentSlot.HAND);
        server.getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    /**
     * Checks that without {@code com.island.build} a player can neither break nor place blocks in the world of villages
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Without com.island.build nobody breaks or places blocks in the world of villages")
    void buildingNeedsPermission() {
        final Block block = stone(villages);

        assertTrue(breakCancelled(block), "Block broken");
        assertTrue(placeCancelled(block), "Block placed");
    }

    /**
     * Checks that with {@code com.island.build} a player can both break and place blocks in the world of villages
     *
     * @since 4.0
     */
    @Test
    @DisplayName("With com.island.build a player can break and place blocks in the world of villages")
    void buildingWithPermission() {
        player.addAttachment(plugin, "com.island.build", true);
        final Block block = stone(villages);

        assertFalse(breakCancelled(block), "Block not broken");
        assertFalse(placeCancelled(block), "Block not placed");
    }

    /**
     * Checks that a player can break and place blocks in a world other than the world of villages
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Other worlds are not protected")
    void otherWorldsUntouched() {
        final Block block = stone(server.getWorld("world"));

        assertFalse(breakCancelled(block), "Block not broken");
        assertFalse(placeCancelled(block), "Block not placed");
    }

    /**
     * Checks that in the world of villages a piston that would move a block is stopped, while one that moves nothing is
     * not
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Pistons in the world of villages cannot move blocks")
    void pistonsCannotMoveBlocks() {
        final Block piston = villages.getBlockAt(10, 64, 10);
        piston.setType(Material.PISTON);
        final Block pushed = stone(villages);

        final BlockPistonExtendEvent moving = new BlockPistonExtendEvent(piston, List.of(pushed), BlockFace.NORTH);
        server.getPluginManager().callEvent(moving);
        assertTrue(moving.isCancelled(), "A piston moved a block");

        final BlockPistonExtendEvent empty = new BlockPistonExtendEvent(piston, List.of(), BlockFace.NORTH);
        server.getPluginManager().callEvent(empty);
        assertFalse(empty.isCancelled(), "A piston moving nothing was stopped");
    }
}
