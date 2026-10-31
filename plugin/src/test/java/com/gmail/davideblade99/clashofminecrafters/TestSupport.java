package com.gmail.davideblade99.clashofminecrafters;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.InvalidDescriptionException;
import org.bukkit.plugin.PluginDescriptionFile;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginManagerMock;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Methods shared by the tests of the plugin. Each one does a step that many tests need: starting a MockBukkit server
 * with {@link CoM} loaded, replacing with a stand-in a plugin that cannot run on MockBukkit (e.g. WorldEdit), or
 * setting state of the plugin that has no setter.
 *
 * @since 4.0
 */
public final class TestSupport {

    /**
     * Enforce non-instantiability with a private constructor
     *
     * @since 4.0
     */
    private TestSupport() {
        throw new IllegalAccessError();
    }

    /**
     * Creates the main world and registers an empty plugin for each dependency in plugin.yml ({@code depend}), which
     * {@link CoM} needs in order to start
     *
     * @param server Server to prepare
     *
     * @since 4.0
     */
    public static void prepareServer(final ServerMock server) {
        server.addSimpleWorld("world");
        for (String dependency : description().getDepend())
            MockBukkit.createMockPlugin(dependency);
    }

    /**
     * Reads the plugin.yml that Maven builds into the test classpath
     *
     * @return Description of the plugin
     *
     * @since 4.0
     */
    public static PluginDescriptionFile description() {
        try (InputStream stream = Objects.requireNonNull(CoM.class.getResourceAsStream("/plugin.yml"))) {
            return new PluginDescriptionFile(stream);
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        } catch (final InvalidDescriptionException e) {
            throw new IllegalStateException("plugin.yml is not valid", e);
        }
    }

    /**
     * Loads and enables CoM with the default config.yml
     *
     * @param server Server on which CoM is loaded
     *
     * @return The enabled plugin
     *
     * @see #loadPlugin(ServerMock, Consumer)
     *
     * @since 4.0
     */
    public static CoM loadPlugin(final ServerMock server) {
        return loadPlugin(server, config -> {
        });
    }

    /**
     * Loads and enables CoM with the default config.yml, after the given changes. The update check is always off, so
     * tests never contact Spigot.
     * <p>
     * CoM reads config.yml from its data folder, so the file is created there before the plugin is enabled.
     *
     * @param server  Server on which CoM is loaded
     * @param changes Changes made to the default config.yml before it is written
     *
     * @return The enabled plugin
     *
     * @since 4.0
     */
    public static CoM loadPlugin(final ServerMock server, final Consumer<YamlConfiguration> changes) {
        final PluginManagerMock pluginManager = server.getPluginManager();
        final CoM plugin = (CoM) pluginManager.loadPlugin(CoM.class, new Object[0]);

        final YamlConfiguration config = defaultConfig();
        config.set("Check for update", false);
        changes.accept(config);
        try {
            config.save(new File(plugin.getDataFolder(), "config.yml"));
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }

        pluginManager.addPermissions(plugin.getDescription().getPermissions());
        pluginManager.enablePlugin(plugin);
        return plugin;
    }

    /**
     * Reads the config.yml that the plugin ships in its jar
     *
     * @return Configuration with the default values of the plugin
     *
     * @since 4.0
     */
    public static YamlConfiguration defaultConfig() {
        try (InputStream stream = Objects.requireNonNull(CoM.class.getResourceAsStream("/config.yml"));
             Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Adds a player with an open top {@link org.bukkit.inventory.Inventory}: the player's own inventory.
     * A real server always has one (the crafting grid when nothing is open), MockBukkit has none, and {@link CoM} reads
     * it when it stops: one is opened to avoid a {@link NullPointerException}.
     *
     * @param server Server to which the player is added
     * @param name   Name of the player
     *
     * @return The new player
     *
     * @since 4.0
     */
    public static PlayerMock addPlayer(final ServerMock server, final String name) {
        final PlayerMock player = server.addPlayer(name);
        player.openInventory(player.getInventory());
        return player;
    }
}
