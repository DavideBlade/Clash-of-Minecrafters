package com.gmail.davideblade99.clashofminecrafters;

import com.gmail.davideblade99.clashofminecrafters.handler.VillageHandler;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.GameRules;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the start of the plugin on a MockBukkit server.
 *
 * @since 4.0
 */
final class PluginEnableTest {

    /**
     * Server of the test
     *
     * @since 4.0
     */
    private ServerMock server;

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
     * Takes the messages the console received since the last call, without their colour codes
     *
     * @return The messages, oldest first
     *
     * @since 4.0
     */
    private List<String> consoleMessages() {
        final List<String> messages = new ArrayList<>();
        String message;
        while ((message = server.getConsoleSender().nextMessage()) != null)
            messages.add(message.replaceAll("§.", ""));
        return messages;
    }

    /**
     * Checks that the plugin starts when the plugins it depends on are installed
     *
     * @since 4.0
     */
    @Test
    @DisplayName("The plugin starts when its dependencies are installed")
    void enablesWithDependencies() {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);

        final CoM plugin = TestSupport.loadPlugin(server);

        assertTrue(plugin.isEnabled(), "The plugin did not start: " + consoleMessages());
    }

    /**
     * Checks that every command of plugin.yml has an {@link org.bukkit.command.CommandExecutor executor} of the plugin
     * once the plugin has started
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Every command of plugin.yml is handled by the plugin")
    void handlesEveryCommand() {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);

        final CoM plugin = TestSupport.loadPlugin(server);

        // Until the plugin sets an executor, Bukkit uses the plugin itself
        for (String name : plugin.getDescription().getCommands().keySet())
            assertNotSame(plugin, plugin.getCommand(name).getExecutor(), "No executor for /" + name);
    }

    /**
     * Checks that the plugin stops safely (without printing any stack trace) when WorldEdit is missing
     *
     * @since 4.0
     */
    @Test
    @DisplayName("The plugin stops safely if WorldEdit is missing")
    void disablesWithoutWorldEdit() {
        server = MockBukkit.mock();
        server.addSimpleWorld("world");
        for (String dependency : TestSupport.description().getDepend())
            if (!dependency.equals("WorldEdit"))
                MockBukkit.createMockPlugin(dependency);

        // Unexpected errors in onEnable are printed to the standard error
        final PrintStream standardError = System.err;
        final ByteArrayOutputStream errors = new ByteArrayOutputStream();
        System.setErr(new PrintStream(errors, true, StandardCharsets.UTF_8));
        final CoM plugin;
        try {
            plugin = TestSupport.loadPlugin(server);
        } finally {
            System.setErr(standardError);
        }

        assertFalse(plugin.isEnabled(), "The plugin started without WorldEdit");
        assertFalse(errors.toString(StandardCharsets.UTF_8).contains("Exception"), "Unexpected error: " + errors);
    }

    /**
     * Checks that on a Minecraft version that is not among the tested ones the plugin starts and warns on the console
     * that it may not work properly
     *
     * @since 4.0
     */
    @Test
    @DisplayName("On an untested Minecraft version the plugin warns but starts")
    void warnsOnUntestedVersion() {
        server = MockBukkit.mock(new ServerMock() {
            @Override
            public String getVersion() {
                return "1-Spigot-test (MC: 0.1)"; // Not a Minecraft release
            }
        });
        TestSupport.prepareServer(server);

        final CoM plugin = TestSupport.loadPlugin(server);

        assertTrue(plugin.isEnabled(), "The plugin did not start on an untested version");
        assertTrue(consoleMessages().stream().anyMatch(message -> message.contains("may not work properly")),
                "No warning about the untested version");
    }

    /**
     * Checks that the {@linkplain VillageHandler#VILLAGE_WORLD_NAME world of villages} is created with its
     * {@linkplain VillageHandler#GAME_RULES game rules}, difficulty, auto save and PvP setting, and that its spawn area is
     * not kept loaded
     *
     * @since 4.0
     */
    @Test
    @DisplayName("The world of villages has its rules")
    void createsVillageWorld() throws ReflectiveOperationException {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);

        TestSupport.loadPlugin(server);

        final World world = server.getWorld(VillageHandler.VILLAGE_WORLD_NAME);
        assertNotNull(world, "The world of villages was not created");
        for (VillageHandler.GameRuleSetting rule : VillageHandler.GAME_RULES) {
            // The newest name of each rule, which MockBukkit's Paper API declares in GameRules
            final GameRule<?> gameRule = (GameRule<?>) GameRules.class.getField(rule.names().get(0)).get(null);
            assertEquals(rule.value(), world.getGameRuleValue(gameRule), rule.names().get(0));
        }
        assertEquals(Difficulty.PEACEFUL, world.getDifficulty(), "Difficulty");
        assertTrue(world.isAutoSave(), "Auto save");
        assertFalse(world.getKeepSpawnInMemory(), "Spawn area kept loaded");
        assertTrue(world.getPVP(), "PvP must be on: troops are NPC players");
    }
}
