/*
 * Copyright (c) DavideBlade.
 *
 * All Rights Reserved.
 */

package com.gmail.davideblade99.clashofminecrafters;

import com.gmail.davideblade99.clashofminecrafters.Updater.ResponseHandler;
import com.gmail.davideblade99.clashofminecrafters.command.CommandFramework;
import com.gmail.davideblade99.clashofminecrafters.command.label.*;
import com.gmail.davideblade99.clashofminecrafters.handler.*;
import com.gmail.davideblade99.clashofminecrafters.listener.inventory.ShopClick;
import com.gmail.davideblade99.clashofminecrafters.listener.player.*;
import com.gmail.davideblade99.clashofminecrafters.listener.village.*;
import com.gmail.davideblade99.clashofminecrafters.menu.holder.MenuInventoryHolder;
import com.gmail.davideblade99.clashofminecrafters.message.MessageKey;
import com.gmail.davideblade99.clashofminecrafters.message.Messages;
import com.gmail.davideblade99.clashofminecrafters.player.User;
import com.gmail.davideblade99.clashofminecrafters.schematic.awe.AsyncWEPaster;
import com.gmail.davideblade99.clashofminecrafters.schematic.worldedit.WEPaster;
import com.gmail.davideblade99.clashofminecrafters.setting.Settings;
import com.gmail.davideblade99.clashofminecrafters.storage.DatabaseFactory;
import com.gmail.davideblade99.clashofminecrafters.storage.PlayerDatabase;
import com.gmail.davideblade99.clashofminecrafters.storage.sql.AbstractSQLDatabase;
import com.gmail.davideblade99.clashofminecrafters.util.bukkit.MessageUtil;
import com.gmail.davideblade99.clashofminecrafters.world.PlainsEmptyWorldGenerator;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.event.HandlerList;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.java.JavaPluginLoader;
import org.primesoft.asyncworldedit.api.IAsyncWorldEdit;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.UUID;

/**
 * Main plugin class
 * <p>
 * The getters of the parts of the plugin, such as {@link #getConfig()} and {@link #getPlayerHandler()}, return an
 * instance only while the plugin is enabled ({@link #isEnabled()}): while it is disabled they return {@code null}.
 *
 * @since 4.0
 */
public class CoM extends JavaPlugin {

    /**
     * Formatter used by the whole plugin which formats dates to something like "[17-03-2001 19:18:35]" for any given
     * {@link LocalDateTime}.
     */
    public static final DateTimeFormatter DATE_FORMAT = new DateTimeFormatterBuilder().appendLiteral('[').appendPattern("dd-MM-yyyy HH:mm:ss").appendLiteral(']').toFormatter();

    /**
     * List of Minecraft versions on which the plugin has been tested
     *
     * @since 4.0
     */
    private final static String[] TESTED_VERSIONS = {"1.18", "1.19", "1.20", "1.21", "26.1", "26.2", "26.3"};

    private static CoM instance;

    private Settings settings;
    private PlayerDatabase database;
    private PlayerHandler playerHandler;
    private ClanHandler clanHandler;
    private VillageHandler villageHandler;
    private SchematicHandler schematicHandler;
    private WarHandler warHandler;
    private BuildingTroopRegistry buildingTroopRegistry;
    private UpgradeHandler upgradeHandler;

    public CoM() {
        super();
    }

    protected CoM(@Nonnull final JavaPluginLoader loader, @Nonnull final PluginDescriptionFile description, @Nonnull final File dataFolder, @Nonnull final File file) {
        super(loader, description, dataFolder, file);
    }

    //TODO: quando possibile non usare questo metodo statico ma passare l'istanza col costruttore
    public static CoM getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        try {
            if (!checkVersion()) {
                MessageUtil.sendError("This version has been tested on the following versions:" + String.join(", ", TESTED_VERSIONS));
                MessageUtil.sendError("The server is on a different version and the plugin may not work properly");
            }

            instance = this;
            settings = new Settings(this);
            try {
                database = DatabaseFactory.getInstance(this);
            } catch (final Exception ignored) {
                disablePlugin();
                return;
            }
            playerHandler = new PlayerHandler(this);
            clanHandler = new ClanHandler(this);
            villageHandler = new VillageHandler(this);
            schematicHandler = new SchematicHandler(this);
            warHandler = new WarHandler(this);
            buildingTroopRegistry = new BuildingTroopRegistry(this);
            upgradeHandler = new UpgradeHandler(this);

            registerListeners();
            registerCommands();

            final String pluginVersion = getDescription().getVersion();

            if (settings.isCheckForUpdate()) {
                new Updater(this).checkForUpdate(new ResponseHandler() {
                    @Override
                    public void onUpdateFound(@Nonnull final String newVersion) {
                        final String currentVersion = pluginVersion.contains(" ") ? pluginVersion.split(" ")[0] : pluginVersion;

                        MessageUtil.sendWarning("Found a new version: " + newVersion + " (Yours: v" + currentVersion + ")");
                        MessageUtil.sendWarning("Download it on spigot:");
                        MessageUtil.sendWarning("spigotmc.org/resources/31180");
                    }
                });
            }

            playerHandler.loadUUIDMap();

            // Check for all dependencies
            if (!checkDependencies())
                return; // The plugin has been disabled because a dependency is missing


            new Messages(this); // Setup messages files

            // Create and save village world
            setupVillageWorld();


            // Saves in cache players already online (possible in case of reload)
            for (Player player : Bukkit.getOnlinePlayers())
                getUser(player);


            if (pluginVersion.contains("alpha"))
                MessageUtil.sendWarning("WARNING! This is an alpha version and backward compatibility of future versions is not guaranteed. Do not use on active servers.");
            MessageUtil.sendWarning("Clash of minecrafters has been enabled. (Version: " + pluginVersion + ")");
        } catch (final Throwable throwable) {
            // Any unexpected issues not handled
            throwable.printStackTrace();

            disablePlugin();
        }
    }

    @Override
    public void onDisable() {
        // If the plugin has not been completely enabled, warHandler may be null
        if (warHandler != null)
            warHandler.removeAllIslandsUnderAttack(Messages.getMessage(MessageKey.RELOAD)); // Stop all raids

        // Close all plugin menus
        for (Player player : Bukkit.getOnlinePlayers())
            if (getTopInventory(player).getHolder() instanceof MenuInventoryHolder)
                player.closeInventory();

        Bukkit.getScheduler().cancelTasks(this);
        HandlerList.unregisterAll(this);

        if (database instanceof AbstractSQLDatabase)
            ((AbstractSQLDatabase) database).shutdown();

        instance = null;
        settings = null;
        database = null;
        playerHandler = null;
        clanHandler = null;
        villageHandler = null;
        schematicHandler = null;
        warHandler = null;
        buildingTroopRegistry = null;
        upgradeHandler = null;

        MessageUtil.sendWarning("Clash of minecrafters has been disabled. (Version: " + getDescription().getVersion() + ")");
    }

    @Override
    @Nonnull
    public Settings getConfig() {
        return settings;
    }

    @Nonnull
    public PlayerDatabase getDatabase() {
        return database;
    }

    @Nonnull
    public PlayerHandler getPlayerHandler() {
        return playerHandler;
    }

    @Nonnull
    public ClanHandler getClanHandler() {
        return clanHandler;
    }

    @Nonnull
    public VillageHandler getVillageHandler() {
        return villageHandler;
    }

    @Nonnull
    public SchematicHandler getSchematicHandler() {
        return schematicHandler;
    }

    @Nonnull
    public WarHandler getWarHandler() {
        return warHandler;
    }

    /**
     * @return Building troop register {@link BuildingTroopRegistry}
     * @since 3.2.2
     */
    @Nonnull
    public BuildingTroopRegistry getBuildingTroopRegistry() {
        return buildingTroopRegistry;
    }

    @Nonnull
    public UpgradeHandler getUpgradeManager() {
        return upgradeHandler;
    }

    // This will create a new user if there is not a match
    @Nonnull
    public User getUser(@Nonnull final Player player) {
        User user = playerHandler.getPlayer(player.getUniqueId());

        if (user == null)
            /*
             * If the player has never entered the server a new User will be created
             * but it will not be cached (it will be done only at the next get)
             */
            //TODO: inserire in cache fin da subito
            user = new User(this, player);
        else
            /*
             * Each time a search is made for a player, who has already entered the server at least once,
             * his corresponding User will be cached. If the player is not online at that time (or is trying to enter,
             * for example at the AsyncPlayerPreLoginEvent, and thus is not yet in the list of online players),
             * the User will have an OfflinePlayer instead of a Player as a reference (player base).
             * As a result, it will be considered as an offline player and therefore
             * will not receive messages, be teleported, etc.
             * If I do not update the reference with User#setBasePlayer(Player), even though
             * the player has logged in and therefore now online, he will still be considered offline
             * and therefore will continue to be treated as such (no messages, teleports, etc.).
             */
            user.setBasePlayer(player);

        return user;
    }

    // This will return null if there is not a match
    @Nullable
    public User getUser(@Nonnull final UUID uuid) {
        //TODO: viene inserito in cache fin da subito?
        return playerHandler.getPlayer(uuid);
    }

    // This will return null if there is not a match
    @Nullable
    public User getUser(@Nonnull final String playerName) {
        //TODO: viene inserito in cache fin da subito?
        return playerHandler.getPlayer(playerName);
    }

    public void disablePlugin() {
        if (isEnabled()) {
            // Notify that the plugin will be disabled
            Bukkit.getPluginManager().callEvent(new PluginDisableEvent(this));

            // Disable the plugin
            setEnabled(false);
        }
    }

    /**
     * Returns the top {@link Inventory} of the {@link InventoryView} a player has open, as
     * {@link InventoryView#getTopInventory()} does
     *
     * @param player Player whose open view is read
     *
     * @return The inventory open at the top of the view
     *
     * @since 4.0
     */
    @Nonnull
    private static Inventory getTopInventory(@Nonnull final Player player) {
        // getTopInventory() exists on every version, but InventoryView is an abstract class up to Minecraft 1.20 and an
        // interface from 1.21: a direct call compiled against one does not link on the other, a reflective call does
        try {
            return (Inventory) InventoryView.class.getMethod("getTopInventory").invoke(player.getOpenInventory());
        } catch (final ReflectiveOperationException e) {
            throw new IllegalStateException("Unable to get the inventory open by " + player.getName(), e);
        }
    }

    /**
     * Sets a boolean {@link GameRule} in a {@link World}. If none of the specified names exists on the server, the rule
     * is not set and an error is logged.
     *
     * @param world World in which to set the rule
     * @param value Value of the rule
     * @param names Names of the field of {@link GameRule} that holds the rule (e.g. {@code "KEEP_INVENTORY"} for
     *              {@link GameRule#KEEP_INVENTORY}), tried in order: the first one that exists on the server is used
     *
     * @since 4.0
     */
    @SuppressWarnings("unchecked")
    private static void setGameRule(@Nonnull final World world, final boolean value, @Nonnull final String... names) {
        // In Minecraft 1.21.11 GameRule became an interface and some rules were renamed: the constant is read by name,
        // so that the plugin compiled against the 1.18 API finds it on every version
        for (String name : names) {
            final GameRule<Boolean> rule;
            try {
                rule = (GameRule<Boolean>) GameRule.class.getField(name).get(null);
            } catch (final ReflectiveOperationException ignored) {
                continue; // Not on this version: try the next name
            }

            world.setGameRule(rule, value);
            return;
        }

        MessageUtil.sendError("The game rule " + String.join("/", names) + " does not exist on this version: it was not set in the world of villages.");
    }

    private void setupVillageWorld() {
        final World world = getServer().createWorld(new WorldCreator(VillageHandler.VILLAGE_WORLD_NAME).generator(new PlainsEmptyWorldGenerator())); // Load or create world

        // Setup world
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setPVP(true); // Troops (NPCs) are players, so PvP must be enabled (a listener prevents pvp between players)
        world.setSpawnFlags(true, false);
        world.setAutoSave(true);
        world.setKeepSpawnInMemory(false);

        world.setAnimalSpawnLimit(0);
        world.setMonsterSpawnLimit(0);
        world.setWaterAnimalSpawnLimit(0);

        for (VillageHandler.GameRuleSetting rule : VillageHandler.GAME_RULES)
            setGameRule(world, rule.value(), rule.names().toArray(new String[0]));


        MessageUtil.sendInfo("World of villages has been loaded.");
    }

    /**
     * Checks that WorldEdit is enabled and chooses the plugin that pastes the schematics: AsyncWorldEdit if it is
     * enabled, otherwise WorldEdit
     *
     * @return {@code true} if WorldEdit is enabled, otherwise {@code false}
     *
     * @since 4.0
     */
    private boolean checkDependencies() {
        final Plugin worldEdit = Bukkit.getPluginManager().getPlugin("WorldEdit");
        if (worldEdit == null || !worldEdit.isEnabled()) {
            MessageUtil.sendError("WorldEdit should handle the schematic(s) but it isn't enabled.");
            MessageUtil.sendError("Clash of minecrafters " + getDescription().getVersion() + " was disabled.");
            disablePlugin();
            return false;
        }

        // If installed, use AsyncWorldEdit for schematic
        final Plugin awe = Bukkit.getPluginManager().getPlugin("AsyncWorldEdit");
        if (awe != null && awe.isEnabled()) {
            schematicHandler.setSchematicPaster(new AsyncWEPaster(this, (IAsyncWorldEdit) awe));
            return true;
        }

        // Use WorldEdit if there are no other alternative plugins
        schematicHandler.setSchematicPaster(new WEPaster());
        return true;
    }

    private void registerCommands() {
        CommandFramework.register(this, new ClanCommand(this));
        CommandFramework.register(this, new IslandCommand(this));
        CommandFramework.register(this, new TakeCommand(this));
        CommandFramework.register(this, new AddCommand(this));
        CommandFramework.register(this, new RaidCommand(this));
        CommandFramework.register(this, new BalanceCommand(this));
        CommandFramework.register(this, new OpenCommand(this));
        CommandFramework.register(this, new UpgradeCommand(this));
        CommandFramework.register(this, new ComCommand(this));
        CommandFramework.register(this, new WarCommand(this));
        CommandFramework.register(this, new TrophiesCommand(this));
        CommandFramework.register(this, new ExtractorsCommand(this));
    }

    private void registerListeners() {
        final PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new PlayerJoin(this), this);
        pm.registerEvents(new ShopClick(this), this);
        pm.registerEvents(new PlayerMove(this), this);
        pm.registerEvents(new BuildingTroopDamage(this), this);
        pm.registerEvents(new BuildingTroopDeath(this), this);
        pm.registerEvents(new PlayerDeath(this), this);
        pm.registerEvents(new PlayerQuit(this), this);
        pm.registerEvents(new AsyncPlayerPreLogin(this), this);
        pm.registerEvents(new RaidWin(this), this);
        pm.registerEvents(new RaidLost(this), this);
        pm.registerEvents(new AntiGrief(this), this);
    }

    /**
     * @return true if the Minecraft server version is supported, otherwise false
     */
    private boolean checkVersion() {
        final String serverVersion = Bukkit.getVersion();
        for (String version : TESTED_VERSIONS)
            if (serverVersion.contains(version))
                return true;

        return false;
    }
}