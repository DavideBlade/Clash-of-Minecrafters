package com.gmail.davideblade99.clashofminecrafters.command;

import com.gmail.davideblade99.clashofminecrafters.CoM;
import com.gmail.davideblade99.clashofminecrafters.TestSupport;
import com.gmail.davideblade99.clashofminecrafters.message.MessageKey;
import com.gmail.davideblade99.clashofminecrafters.message.Messages;
import com.gmail.davideblade99.clashofminecrafters.player.User;
import com.gmail.davideblade99.clashofminecrafters.player.currency.Currencies;
import com.gmail.davideblade99.clashofminecrafters.setting.ElixirExtractorLevel;
import com.gmail.davideblade99.clashofminecrafters.setting.GoldExtractorLevel;
import com.gmail.davideblade99.clashofminecrafters.util.bukkit.ColorUtil;
import com.gmail.davideblade99.clashofminecrafters.util.geometric.Vector;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.lang.reflect.Field;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests buying and upgrading buildings with /upgrade, on a MockBukkit server where schematics are pasted without
 * placing blocks.
 *
 * @since 4.0
 */
final class UpgradeCommandTest {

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
     * Player of the test, an operator
     *
     * @since 4.0
     */
    private PlayerMock player;

    /**
     * {@link User} of {@link #player}
     *
     * @since 4.0
     */
    private User user;

    /**
     * Location inside the village of {@link #user}
     *
     * @since 4.0
     */
    private Location insideVillage;

    /**
     * Starts a server with the plugin, whose schematics are pasted without WorldEdit, and an operator who has a village
     * and stands inside it
     *
     * @since 4.0
     */
    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);
        plugin = TestSupport.loadPlugin(server);
        TestSupport.pasteWithoutWorldEdit(plugin);
        player = TestSupport.addPlayer(server, "Alice");
        player.setOp(true);
        user = plugin.getUser(player);
        insideVillage = TestSupport.giveVillage(server, user);
        TestSupport.teleport(player, insideVillage);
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
     * Gets the settings of a level of the gold extractor
     *
     * @param level Level of the gold extractor
     *
     * @return The settings of that level in {@code config.yml}
     *
     * @since 4.0
     */
    private GoldExtractorLevel goldExtractor(final int level) {
        return plugin.getConfig().getExistingGoldExtractor(level);
    }

    /**
     * Checks that {@code /upgrade gold_extractor} places a gold extractor of level 1 and takes its price
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Buying a gold extractor places it and takes its price")
    void buyGoldExtractor() {
        final GoldExtractorLevel first = goldExtractor(1);
        user.addBalance(first.price, first.currency);
        final int before = user.getBalance(first.currency);

        player.performCommand("upgrade gold_extractor");

        assertNotNull(user.getGoldExtractor(), "No gold extractor");
        assertEquals(1, user.getGoldExtractor().getLevel());
        assertEquals(before - first.price, user.getBalance(first.currency), "Price not taken");
    }

    /**
     * Checks that {@code /upgrade gold_extractor} on an existing gold extractor raises it by one level and takes the
     * price of the new level
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Upgrading the gold extractor raises its level and takes the price of the new level")
    void upgradeGoldExtractor() {
        final GoldExtractorLevel first = goldExtractor(1), second = goldExtractor(2);
        user.addBalance(first.price, first.currency);
        player.performCommand("upgrade gold_extractor");
        user.addBalance(second.price, second.currency);
        final int before = user.getBalance(second.currency);

        player.performCommand("upgrade gold_extractor");

        assertEquals(2, user.getGoldExtractor().getLevel());
        assertEquals(before - second.price, user.getBalance(second.currency), "Price not taken");
    }

    /**
     * Checks that {@code /upgrade gold_extractor} buys nothing when the player cannot pay
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Without enough money nothing is bought")
    void notEnoughMoney() {
        final GoldExtractorLevel first = goldExtractor(1);
        user.removeBalance(Integer.MAX_VALUE, first.currency);

        player.performCommand("upgrade gold_extractor");

        assertNull(user.getGoldExtractor(), "Gold extractor bought without money");
    }

    /**
     * Checks that {@code /upgrade gold_extractor} places nothing, and takes no price, when the player stands outside
     * the village
     *
     * @since 4.0
     */
    @Test
    @DisplayName("A new building can only be placed inside the player's village")
    void outsideVillage() {
        final GoldExtractorLevel first = goldExtractor(1);
        user.addBalance(first.price, first.currency);
        final int balance = user.getBalance(first.currency);
        TestSupport.teleport(player, insideVillage.clone().add(200, 0, 200));

        player.performCommand("upgrade gold_extractor");

        assertNull(user.getGoldExtractor(), "Gold extractor placed outside the village");
        assertEquals(balance, user.getBalance(first.currency), "Price taken anyway");
    }

    /**
     * Checks that {@code /upgrade gold_extractor} buys nothing for a player who has no village
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Without a village nothing can be bought")
    void withoutVillage() {
        final PlayerMock homeless = TestSupport.addPlayer(server, "Bob");
        homeless.setOp(true);
        final User bob = plugin.getUser(homeless);
        bob.addBalance(goldExtractor(1).price, goldExtractor(1).currency);

        homeless.performCommand("upgrade gold_extractor");

        assertNull(bob.getGoldExtractor());
    }

    /**
     * Checks that buying the gold extractor adds to the balance what the elixir extractor produced until then
     *
     * @throws ReflectiveOperationException If the time of the last collection cannot be changed
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Buying the first gold extractor keeps what the elixir extractor produced")
    void firstExtractorKeepsProduction() throws ReflectiveOperationException {
        user.newElixirExtractor(new Vector(20, 64, -20), new Vector(24, 68, -24));
        final Field collectionTime = User.class.getDeclaredField("collectionTime");
        collectionTime.setAccessible(true);
        final int hours = 3;
        collectionTime.set(user, LocalDateTime.now().minusHours(hours)); // As if that time had passed
        final ElixirExtractorLevel elixirExtractor = plugin.getConfig().getExistingElixirExtractor(1);
        final int elixirBefore = user.getElixir();
        user.addBalance(goldExtractor(1).price, goldExtractor(1).currency);

        player.performCommand("upgrade gold_extractor");

        assertNotNull(user.getGoldExtractor(), "No gold extractor");
        assertEquals(elixirBefore + hours * elixirExtractor.production, user.getElixir(), "Elixir produced until then lost");
    }

    /**
     * Checks that {@code /upgrade gold_extractor} answers that the gold extractor cannot be upgraded when it is at its
     * highest level
     *
     * @since 4.0
     */
    @Test
    @DisplayName("At the highest level, /upgrade gold_extractor says that the gold extractor cannot be upgraded")
    void goldExtractorMaxLevel() {
        user.newGoldExtractor(new Vector(0, 64, 0), new Vector(4, 68, -4));
        user.getGoldExtractor().setLevel(plugin.getConfig().getMaxGoldExtractorLevel());
        while (player.nextMessage() != null) ;

        player.performCommand("upgrade gold_extractor");

        final String message = player.nextMessage();
        assertNotNull(message, "No message");
        final String expected = Messages.getMessage(MessageKey.MAX_LEVEL_REACHED, Messages.getMessage(MessageKey.GOLD_EXTRACTOR));
        assertTrue(message.endsWith(ColorUtil.colour(expected)), "Unexpected message: " + message);
    }
}