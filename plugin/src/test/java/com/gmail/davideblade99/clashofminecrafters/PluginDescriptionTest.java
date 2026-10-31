package com.gmail.davideblade99.clashofminecrafters;

import org.bukkit.permissions.Permission;
import org.bukkit.plugin.PluginDescriptionFile;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the auto-generated plugin.yml as Maven builds it, without a server.
 *
 * @since 4.0
 */
final class PluginDescriptionTest {

    /**
     * Description of the plugin, read from plugin.yml
     *
     * @since 4.0
     */
    private static PluginDescriptionFile description;

    /**
     * Reads plugin.yml into {@link #description}
     *
     * @since 4.0
     */
    @BeforeAll
    static void readDescription() {
        description = TestSupport.description();
    }

    /**
     * Checks that {@code api-version} is the oldest supported Minecraft version, which the pom sets in
     * {@code plugin.api-version}
     *
     * @since 4.0
     */
    @Test
    @DisplayName("The API version is the oldest supported Minecraft version of the pom")
    void apiVersionIsOldestSupported() {
        final String oldestSupported = System.getProperty("plugin.api-version");

        assertNotNull(oldestSupported, "plugin.api-version is not set: run the tests with Maven");
        assertEquals(oldestSupported, description.getAPIVersion());
    }

    /**
     * Checks that every child of a permission is itself declared in plugin.yml
     *
     * @since 4.0
     */
    @Test
    @DisplayName("Every child permission is declared")
    void childPermissionsAreDeclared() {
        final Set<String> declared = description.getPermissions().stream()
                .map(Permission::getName)
                .collect(Collectors.toSet());

        for (Permission permission : description.getPermissions())
            for (String child : permission.getChildren().keySet())
                assertTrue(declared.contains(child), permission.getName() + " has an undeclared child: " + child);
    }
}
