package com.gmail.davideblade99.clashofminecrafters;

import com.gmail.davideblade99.clashofminecrafters.exception.PastingException;
import com.gmail.davideblade99.clashofminecrafters.handler.VillageHandler;
import com.gmail.davideblade99.clashofminecrafters.player.User;
import com.gmail.davideblade99.clashofminecrafters.player.Village;
import com.gmail.davideblade99.clashofminecrafters.schematic.Schematic;
import com.gmail.davideblade99.clashofminecrafters.schematic.SchematicPaster;
import com.gmail.davideblade99.clashofminecrafters.util.geometric.Size2D;
import com.gmail.davideblade99.clashofminecrafters.util.geometric.Size3D;
import com.gmail.davideblade99.clashofminecrafters.util.geometric.Vector;
import com.gmail.davideblade99.clashofminecrafters.util.thread.NullableCallback;
import org.bukkit.Location;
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
import java.lang.reflect.Field;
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
     * Width, height and length of the schematics used during the tests
     *
     * @since 4.0
     */
    private static final int SCHEMATIC_SIZE = 5;

    /**
     * Width and length of the village used for the tests
     *
     * @since 4.0
     */
    private static final int VILLAGE_SIZE = 50;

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

    /**
     * Teleports a player and opens again the player's own inventory as top inventory, which MockBukkit closes on
     * teleport. A real server always has one (the crafting grid when nothing is open), MockBukkit has none, and {@link CoM} reads
     * it when it stops: one is opened to avoid a {@link NullPointerException}.
     *
     * @param player   Player to teleport
     * @param location Destination of the player
     *
     * @since 4.0
     */
    public static void teleport(final PlayerMock player, final Location location) {
        player.teleport(location);
        player.openInventory(player.getInventory());
    }

    /**
     * Replaces the schematic paster with one that places no blocks and reports success at once, since WorldEdit does
     * not run on MockBukkit. Every schematic is a cube of {@value #SCHEMATIC_SIZE} blocks.
     *
     * @param plugin Plugin whose paster is replaced
     *
     * @since 4.0
     */
    public static void pasteWithoutWorldEdit(final CoM plugin) {
        plugin.getSchematicHandler().setSchematicPaster(new SchematicPaster() {
            @Override
            public void paste(final Schematic schematic, final Location location, final NullableCallback<PastingException> completionHandler) {
                schematic.paste(location, completionHandler);
            }

            @Override
            public Schematic getSchematic(final File schematic) {
                return new Schematic() {
                    private Location origin;

                    @Override
                    public void paste(final Location location, final NullableCallback<PastingException> completionHandler) {
                        origin = location;
                        completionHandler.call(null);
                    }

                    @Override
                    public Size3D getSize() {
                        return new Size3D(SCHEMATIC_SIZE, SCHEMATIC_SIZE, SCHEMATIC_SIZE);
                    }

                    @Override
                    public Location getOrigin() {
                        return origin;
                    }
                };
            }
        });
    }

    /**
     * Gives the user a village without expansions, of {@value #VILLAGE_SIZE} x {@value #VILLAGE_SIZE} blocks, whose
     * north-west corner is at x = 0, z = 0 of the world of villages.
     *
     * @param server Server with the world of villages
     * @param user   User who gets the village
     *
     * @return A location inside the village, at y = 65
     *
     * @since 4.0
     */
    public static Location giveVillage(final ServerMock server, final User user) {
        final Location spawn = new Location(server.getWorld(VillageHandler.VILLAGE_WORLD_NAME), 10, 65, -10);
        try {
            final Field village = User.class.getDeclaredField("village");
            village.setAccessible(true);
            village.set(user, new Village(user.getBase().getUniqueId(), spawn, new Vector(0, 64, 0), new Size2D(VILLAGE_SIZE), new Size2D(0)));
        } catch (final ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return spawn.clone();
    }
}
