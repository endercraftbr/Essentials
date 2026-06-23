package com.earth2me.essentials;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class GlobalKitCooldownConfigTest {
    private Essentials ess;
    private ServerMock server;

    @BeforeEach
    public void setUp() {
        this.server = MockBukkit.mock();
        Essentials.TESTING = true;
        ess = MockBukkit.load(Essentials.class);
    }

    @AfterEach
    public void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    public void testGlobalKitCooldownsAreDisabledByDefault() {
        assertFalse(ess.getSettings().isGlobalKitCooldownsEnabled());
        assertFalse(ess.getGlobalKitCooldownStore().isEnabled());
    }

    @Test
    public void testSqlStorageUsesLegacyGlobalKitCooldownConnectionConfig() throws Exception {
        Files.write(ess.getSettings().getConfigFile().toPath(), String.join("\n",
                "global-kit-cooldowns:",
                "  enabled: true",
                "  jdbc-url: 'jdbc:mariadb://legacy.example:3306/minecraft'",
                "  username: 'legacy_user'",
                "  password: 'legacy_pass'",
                "  table: essentials_kit_cooldowns"
        ).getBytes(StandardCharsets.UTF_8));

        ess.getSettings().reloadConfig();

        assertEquals("jdbc:mariadb://legacy.example:3306/minecraft", ess.getSettings().getSqlStorageJdbcUrl());
        assertEquals("legacy_user", ess.getSettings().getSqlStorageUsername());
        assertEquals("legacy_pass", ess.getSettings().getSqlStoragePassword());
        assertEquals("jdbc:mariadb://legacy.example:3306/minecraft", ess.getSettings().getGlobalKitCooldownsJdbcUrl());
        assertEquals("legacy_user", ess.getSettings().getGlobalKitCooldownsUsername());
        assertEquals("legacy_pass", ess.getSettings().getGlobalKitCooldownsPassword());
    }

    @Test
    public void testSqlStorageUsesSharedMysqlConnectionConfig() throws Exception {
        Files.write(ess.getSettings().getConfigFile().toPath(), String.join("\n",
                "storage:",
                "  mysql:",
                "    jdbc-url: 'jdbc:mariadb://shared.example:3306/minecraft'",
                "    username: 'shared_user'",
                "    password: 'shared_pass'",
                "global-kit-cooldowns:",
                "  enabled: true",
                "  table: essentials_kit_cooldowns"
        ).getBytes(StandardCharsets.UTF_8));

        ess.getSettings().reloadConfig();

        assertEquals("jdbc:mariadb://shared.example:3306/minecraft", ess.getSettings().getSqlStorageJdbcUrl());
        assertEquals("shared_user", ess.getSettings().getSqlStorageUsername());
        assertEquals("shared_pass", ess.getSettings().getSqlStoragePassword());
    }
}
