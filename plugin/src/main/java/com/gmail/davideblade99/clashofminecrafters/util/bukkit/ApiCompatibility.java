/*
 * Copyright (c) DavideBlade.
 *
 * All Rights Reserved.
 */

package com.gmail.davideblade99.clashofminecrafters.util.bukkit;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.Trait;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.block.banner.PatternType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Classes, methods and fields of the Bukkit and Citizens APIs that differ between the versions supported by the
 * plugin. The plugin is compiled against the oldest supported Bukkit API, so it reaches them by name, through
 * {@linkplain java.lang.reflect reflection}.
 * <p>
 * Methods and classes are looked up once, the first time this class is used, and {@link #logMissing()} lists those
 * that the plugin needs and the server does not have. Game rules are looked up when they are set.
 *
 * @since 4.0
 */
public final class ApiCompatibility {

    /**
     * Class {@code org.bukkit.GameRules}, or {@code null} if it does not exist. Paper 1.21.11 moved the constants of
     * the game rules there and keeps those of {@link GameRule} only as deprecated aliases, marked for removal.
     *
     * @since 4.0
     */
    @Nullable
    private static final Class<?> PAPER_GAME_RULES = findClass("org.bukkit.GameRules");

    /**
     * {@link InventoryView#getTopInventory()}, or {@code null} if it does not exist. The method exists on every
     * supported version, but {@link InventoryView} is an abstract class up to Minecraft 1.20 and an interface from
     * 1.21: a direct call compiled against one does not link on the other, a reflective call does.
     *
     * @since 4.0
     */
    @Nullable
    private static final Method GET_TOP_INVENTORY = findMethod(InventoryView.class, "getTopInventory");

    /**
     * {@link PatternType#getByIdentifier(String)}, or {@code null} if it does not exist. The method exists on every
     * supported version, but {@link PatternType} is an enum up to Minecraft 1.20 and an interface from 1.21: a direct
     * call compiled against one does not link on the other, a reflective call does.
     *
     * @since 4.0
     */
    @Nullable
    private static final Method GET_PATTERN_TYPE = findMethod(PatternType.class, "getByIdentifier", String.class);

    /**
     * {@link World#setKeepSpawnInMemory(boolean)}, or {@code null} if it does not exist.
     * <p>
     * Older Minecraft versions keep the area around the spawn point of a world always loaded, even with no player near
     * it, and this method turns that off. Minecraft 1.21.9 removed that feature, so there is nothing to turn off: Spigot
     * deprecates the method and Paper's API marks it for removal.
     *
     * @since 4.1
     */
    @Nullable
    private static final Method SET_KEEP_SPAWN_IN_MEMORY = findMethod(World.class, "setKeepSpawnInMemory", boolean.class);

    /**
     * Citizens trait {@code TargetableTrait}, or {@code null} if it does not exist. It replaced the metadata
     * {@code TARGETABLE} of {@link NPC.Metadata} from Citizens 2.0.36 (November 2024).
     *
     * @since 4.0
     */
    @Nullable
    private static final Class<? extends Trait> TARGETABLE_TRAIT = findTrait("net.citizensnpcs.trait.TargetableTrait");

    /**
     * {@code TargetableTrait#setTargetable(boolean)}, or {@code null} if it does not exist. It exists from Citizens
     * 2.0.36 (November 2024), with {@link #TARGETABLE_TRAIT}.
     *
     * @since 4.0
     */
    @Nullable
    private static final Method SET_TARGETABLE = TARGETABLE_TRAIT == null ? null : findMethod(TARGETABLE_TRAIT, "setTargetable", boolean.class);

    /**
     * Constant {@code TARGETABLE} of {@link NPC.Metadata}, or {@code null} if it does not exist. It exists before
     * Citizens 2.0.36 (November 2024). Its value is read only when used, since reading it initializes all the
     * metadata of Citizens.
     *
     * @since 4.0
     */
    @Nullable
    private static final Field TARGETABLE_METADATA = findField(NPC.Metadata.class, "TARGETABLE");

    /**
     * Enforce non-instantiability with a private constructor
     *
     * @since 4.0
     */
    private ApiCompatibility() {
        throw new IllegalAccessError();
    }

    /**
     * Logs an error for each class, method or field that the server does not have, with what the plugin cannot do
     * without it
     *
     * @since 4.0
     */
    public static void logMissing() {
        findMissing().forEach(MessageUtil::sendError);
    }

    /**
     * Lists the classes, methods and fields that the server does not have
     *
     * @return One message for each of them, saying what the plugin cannot do without it; an empty list if none is
     * missing
     *
     * @since 4.0
     */
    @Nonnull
    static List<String> findMissing() {
        final List<String> missing = new ArrayList<>();

        if (GET_TOP_INVENTORY == null)
            missing.add("InventoryView#getTopInventory() does not exist on this server: when the plugin stops, its open menus are not closed.");
        if (GET_PATTERN_TYPE == null)
            missing.add("PatternType#getByIdentifier(String) does not exist on this server: the banner patterns of the menus are ignored.");
        if (SET_TARGETABLE == null && TARGETABLE_METADATA == null)
            missing.add("Citizens has neither TargetableTrait#setTargetable(boolean) nor NPC.Metadata.TARGETABLE: mobs can target the troops of the villages.");

        return missing;
    }

    /**
     * Returns the top {@link Inventory} of the {@link InventoryView} a player has open, as
     * {@link InventoryView#getTopInventory()} does
     *
     * @param player Player whose open view is read
     *
     * @return The inventory open at the top of the view, or {@code null} if the server does not have
     * {@link InventoryView#getTopInventory()}
     *
     * @throws IllegalStateException If {@link InventoryView#getTopInventory()} throws an exception
     *
     * @since 4.0
     */
    @Nullable
    public static Inventory getTopInventory(@Nonnull final Player player) {
        if (GET_TOP_INVENTORY == null)
            return null;

        try {
            return (Inventory) GET_TOP_INVENTORY.invoke(player.getOpenInventory());
        } catch (final IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Unable to get the inventory open by " + player.getName(), causeOf(e));
        }
    }

    /**
     * Finds a {@link PatternType}, the design of a {@link org.bukkit.block.banner.Pattern} of a
     * {@link org.bukkit.inventory.meta.BannerMeta banner}, by its identifier, as
     * {@link PatternType#getByIdentifier(String)} does
     *
     * @param identifier Identifier of the pattern, as returned by {@link PatternType#getIdentifier()}
     *
     * @return The {@link PatternType} with the specified identifier, or {@code null} if no pattern has it, if the
     * server does not have {@link PatternType#getByIdentifier(String)} or if that method fails
     *
     * @since 4.0
     */
    @Nullable
    public static PatternType getPatternType(@Nonnull final String identifier) {
        if (GET_PATTERN_TYPE == null)
            return null;

        try {
            return (PatternType) GET_PATTERN_TYPE.invoke(null, identifier);
        } catch (final IllegalAccessException | InvocationTargetException ignored) {
            return null;
        }
    }

    /**
     * Sets whether the spawn area of a {@link World} stays loaded when no player is near it, as
     * {@link World#setKeepSpawnInMemory(boolean)} does. Nothing changes on a server without that method (feature removed
     * from Minecraft 1.21.9), where the spawn area is not kept loaded.
     *
     * @param world      World whose spawn area is set
     * @param keepLoaded {@code true} to keep the spawn area loaded, {@code false} to let it unload
     *
     * @throws IllegalStateException If {@link World#setKeepSpawnInMemory(boolean)} throws an exception
     *
     * @since 4.1
     */
    public static void setKeepSpawnInMemory(@Nonnull final World world, final boolean keepLoaded) {
        if (SET_KEEP_SPAWN_IN_MEMORY == null)
            return; // This server doesn't have the feature to keep the spawn area loaded

        try {
            SET_KEEP_SPAWN_IN_MEMORY.invoke(world, keepLoaded);
        } catch (final IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Unable to set whether the spawn area of " + world.getName() + " stays loaded", causeOf(e));
        }
    }

    /**
     * Sets a boolean {@link GameRule} in a {@link World}. If none of the specified names exists on the server, the rule
     * is not set and an error is logged.
     *
     * @param world World in which to set the rule
     * @param value Value of the rule
     * @param names Names of the field of {@link GameRule} that holds the rule (e.g. {@code "KEEP_INVENTORY"} for
     *              {@link GameRule#KEEP_INVENTORY}), tried in order: the first one that exists on the server is used.
     *              On Paper 1.21.11 and later each name is looked up first in {@code org.bukkit.GameRules}.
     *
     * @since 4.0
     */
    @SuppressWarnings("unchecked")
    public static void setGameRule(@Nonnull final World world, final boolean value, @Nonnull final String... names) {
        final Field constant = findGameRule(names);
        if (constant != null)
            world.setGameRule((GameRule<Boolean>) read(constant), value);
        else
            MessageUtil.sendError("The game rule " + String.join("/", names) + " does not exist on this server: it is not set in the world \"" + world.getName() + "\".");
    }

    /**
     * Prevents {@link org.bukkit.entity.Mob mobs} from targeting an {@link NPC}. Nothing changes if Citizens has no
     * way to do it, and an error is logged if it fails.
     *
     * @param npc NPC that mobs must not target
     *
     * @since 4.0
     */
    public static void makeUntargetable(@Nonnull final NPC npc) {
        // TargetableTrait from Citizens 2.0.36 (November 2024), the metadata before
        if (SET_TARGETABLE != null) {
            try {
                SET_TARGETABLE.invoke(npc.getOrAddTrait(TARGETABLE_TRAIT), false);
            } catch (final IllegalAccessException | InvocationTargetException e) {
                MessageUtil.sendError("Unable to prevent mobs from targeting the troops of the villages: " + causeOf(e));
            }
        } else if (TARGETABLE_METADATA != null)
            npc.data().setPersistent((NPC.Metadata) read(TARGETABLE_METADATA), false);
    }

    /**
     * Looks up the field that holds the constant of a game rule. Each name is looked up first in
     * {@code org.bukkit.GameRules}, which only Paper 1.21.11 and later have, then in {@link GameRule}, which has the
     * constants on Spigot and on older Paper.
     *
     * @param names Names of the field (e.g. {@code "KEEP_INVENTORY"} for {@link GameRule#KEEP_INVENTORY}), tried in order
     *
     * @return The field with the first name that exists, or {@code null} if none exists
     *
     * @since 4.0
     */
    @Nullable
    static Field findGameRule(@Nonnull final String... names) {
        for (String name : names) {
            final Field constant = PAPER_GAME_RULES == null ? null : findField(PAPER_GAME_RULES, name);
            if (constant != null)
                return constant;

            final Field oldConstant = findField(GameRule.class, name);
            if (oldConstant != null)
                return oldConstant;
        }

        return null;
    }

    /**
     * Looks up a public Java {@link Method method}
     *
     * @param type       Class or interface declaring or inheriting the method
     * @param name       Name of the method
     * @param parameters Types of the parameters of the method
     *
     * @return The method, or {@code null} if it does not exist
     *
     * @since 4.0
     */
    @Nullable
    private static Method findMethod(@Nonnull final Class<?> type, @Nonnull final String name, @Nonnull final Class<?>... parameters) {
        try {
            return type.getMethod(name, parameters);
        } catch (final NoSuchMethodException | LinkageError e) {
            return null;
        }
    }

    /**
     * Looks up a public Java {@link Field field}, without initializing the {@link Class class} that declares it
     *
     * @param type Class or interface declaring or inheriting the field
     * @param name Name of the field
     *
     * @return The field, or {@code null} if it does not exist
     *
     * @since 4.0
     */
    @Nullable
    private static Field findField(@Nonnull final Class<?> type, @Nonnull final String name) {
        try {
            return type.getField(name);
        } catch (final NoSuchFieldException | LinkageError e) {
            return null;
        }
    }

    /**
     * Looks up a Java {@link Class class} or interface, without initializing it
     *
     * @param name Binary name of the class or interface
     *
     * @return The class or interface, or {@code null} if it does not exist
     *
     * @since 4.0
     */
    @Nullable
    private static Class<?> findClass(@Nonnull final String name) {
        try {
            return Class.forName(name, false, ApiCompatibility.class.getClassLoader());
        } catch (final ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    /**
     * Looks up a Citizens {@link Trait trait}, without initializing it
     *
     * @param name Binary name of the class of the trait
     *
     * @return The class of the trait, or {@code null} if it does not exist or is not a trait
     *
     * @since 4.0
     */
    @Nullable
    private static Class<? extends Trait> findTrait(@Nonnull final String name) {
        final Class<?> type = findClass(name);
        return type != null && Trait.class.isAssignableFrom(type) ? type.asSubclass(Trait.class) : null;
    }

    /**
     * Reads a public static Java {@link Field field}
     *
     * @param constant Field to read
     *
     * @return The value of the field
     *
     * @since 4.0
     */
    @Nullable
    private static Object read(@Nonnull final Field constant) {
        try {
            return constant.get(null);
        } catch (final IllegalAccessException e) {
            throw new IllegalStateException("Unable to read " + constant, e); // Not expected: the field is public
        }
    }

    /**
     * Returns the cause of the failure of {@link Method#invoke(Object, Object...)}: the exception thrown by the invoked
     * method or, if the method could not be invoked, the exception of the reflection itself
     *
     * @param exception Exception thrown by {@link Method#invoke(Object, Object...)}
     *
     * @return The exception wrapped by {@code exception} if it is an {@link InvocationTargetException} with a cause,
     * otherwise {@code exception}
     *
     * @since 4.0
     */
    @Nonnull
    private static Throwable causeOf(@Nonnull final ReflectiveOperationException exception) {
        return exception instanceof InvocationTargetException && exception.getCause() != null ? exception.getCause() : exception;
    }
}
