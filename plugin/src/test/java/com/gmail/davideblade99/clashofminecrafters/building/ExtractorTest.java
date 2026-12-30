package com.gmail.davideblade99.clashofminecrafters.building;

import com.gmail.davideblade99.clashofminecrafters.CoM;
import com.gmail.davideblade99.clashofminecrafters.TestSupport;
import com.gmail.davideblade99.clashofminecrafters.player.User;
import com.gmail.davideblade99.clashofminecrafters.setting.GoldExtractorLevel;
import com.gmail.davideblade99.clashofminecrafters.util.geometric.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.lang.reflect.Field;
import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the production and the collection of the extractors, on a MockBukkit server.
 *
 * @since 4.0
 */
final class ExtractorTest {

    /**
     * Level of the gold extractor whose settings the tests use
     *
     * @since 4.0
     */
    private static final int LEVEL = 1;

    /**
     * Server of the test
     *
     * @since 4.0
     */
    private ServerMock server;

    /**
     * Player of the test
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
     * Settings of {@link #LEVEL} of the gold extractor
     *
     * @since 4.0
     */
    private GoldExtractorLevel level;

    /**
     * Starts a server with the plugin and a player, and reads the settings of {@link #LEVEL} of the gold extractor
     *
     * @since 4.0
     */
    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        TestSupport.prepareServer(server);
        final CoM plugin = TestSupport.loadPlugin(server);
        player = TestSupport.addPlayer(server, "Alice");
        user = plugin.getUser(player);
        level = plugin.getConfig().getExistingGoldExtractor(LEVEL);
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
     * Moves the last collection of the user's extractors back in time, as if that time had passed. The collection time
     * has no setter: the plugin reads the clock directly.
     *
     * @param duration Time by which the last collection is moved back
     *
     * @throws ReflectiveOperationException If the time of the last collection cannot be changed
     *
     * @since 4.0
     */
    private void passTime(final Duration duration) throws ReflectiveOperationException {
        final Field collectionTime = User.class.getDeclaredField("collectionTime");
        collectionTime.setAccessible(true);
        collectionTime.set(user, LocalDateTime.now().minus(duration));
    }

    /**
     * Checks that the resources produced are the hourly production for the whole hours passed, plus the proportional
     * share for the minutes
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Production follows the hourly rate, minutes included")
    void production() {
        final int hours = 2, minutes = 30;
        final LocalDateTime collectedAt = LocalDateTime.now().minusHours(hours).minusMinutes(minutes);

        final int expected = hours * level.production + (int) (minutes * (level.production / 60D));
        assertEquals(expected, user.getResourcesProduced(level, collectedAt));
    }

    /**
     * Checks that the resources produced never exceed the capacity of the extractor, however long ago they were
     * collected
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Production stops at the capacity of the extractor")
    void capacity() {
        final LocalDateTime collectedAt = LocalDateTime.now().minusDays(100);

        assertEquals(level.capacity, user.getResourcesProduced(level, collectedAt));
    }

    /**
     * Checks that {@code /extractors collect} adds to the balance what the extractor produced since the last
     * collection, and leaves the extractor empty
     *
     * @throws ReflectiveOperationException If the time of the last collection cannot be changed
     *
     * @since 4.0
     */
    @Test
    @DisplayName("/extractors collect adds what was produced to the balance")
    void collect() throws ReflectiveOperationException {
        user.newGoldExtractor(new Vector(0, 64, 0), new Vector(4, 70, 4));
        final int hours = 3;
        passTime(Duration.ofHours(hours));
        final int goldBefore = user.getGold();
        player.setOp(true);

        player.performCommand("extractors collect");

        assertEquals(goldBefore + hours * level.production, user.getGold());
        assertEquals(0, user.getResourcesProduced(level, user.getCollectionTime()), "The extractor was not emptied");
    }

    /**
     * Checks that {@code /extractors collect} leaves the balance unchanged when the player has no extractor
     *
     * @since 4.0
     */
    @Test
    @DisplayName("/extractors collect without extractors changes nothing")
    void collectWithoutExtractor() {
        final int goldBefore = user.getGold();
        player.setOp(true);

        player.performCommand("extractors collect");

        assertEquals(goldBefore, user.getGold());
    }
}
