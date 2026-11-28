package com.gmail.davideblade99.clashofminecrafters;

import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests the shutdown of the plugin on a MockBukkit server.
 *
 * @since 4.0
 */
final class PluginDisableTest {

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
     * Checks that stopping the plugin closes its menus and leaves the other inventories open
     *
     * @since 4.0
     */
    @Test
    @DisplayName("When the plugin stops, only its menus are closed")
    void closesMenus() {
        final ServerMock server = MockBukkit.mock();
        TestSupport.prepareServer(server);
        final CoM plugin = TestSupport.loadPlugin(server);
        final PlayerMock inMenu = TestSupport.addPlayer(server, "InMenu");
        final PlayerMock inChest = TestSupport.addPlayer(server, "InChest");
        final Inventory menu = plugin.getConfig().getMenu("Main").getInventory();
        final Inventory chest = server.createInventory(null, 9);
        inMenu.openInventory(menu);
        inChest.openInventory(chest);

        server.getPluginManager().disablePlugin(plugin);

        assertNotSame(menu, inMenu.getOpenInventory().getTopInventory(), "The menu is still open");
        assertSame(chest, inChest.getOpenInventory().getTopInventory(), "Another inventory was closed");
    }
}
