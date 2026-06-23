package com.earth2me.essentials.kits;

import com.earth2me.essentials.storage.sql.SqlConnectionProvider;
import com.earth2me.essentials.storage.sql.SqlTableName;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class SqlGlobalKitCooldownStore implements GlobalKitCooldownStore {
    private final SqlConnectionProvider connectionProvider;
    private final SqlTableName tableName;

    public SqlGlobalKitCooldownStore(final SqlConnectionProvider connectionProvider, final SqlTableName tableName) throws SQLException {
        this.connectionProvider = connectionProvider;
        this.tableName = tableName;
        createTable();
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public long getNextUse(final UUID playerUuid, final String kitName, final double delaySeconds, final long nowMillis) throws SQLException {
        try (Connection connection = getConnection()) {
            return getNextUse(connection, playerUuid, kitName, delaySeconds, nowMillis);
        }
    }

    @Override
    public KitCooldownClaim claim(final UUID playerUuid, final String kitName, final double delaySeconds, final long nowMillis) throws SQLException {
        try (Connection connection = getConnection()) {
            if (insertClaim(connection, playerUuid, kitName, nowMillis)) {
                return KitCooldownClaim.allowed(nowMillis);
            }

            if (updateClaim(connection, playerUuid, kitName, delaySeconds, nowMillis)) {
                return KitCooldownClaim.allowed(nowMillis);
            }

            return KitCooldownClaim.denied(getNextUse(connection, playerUuid, kitName, delaySeconds, nowMillis));
        }
    }

    @Override
    public void rollbackClaim(final UUID playerUuid, final String kitName, final long claimedTimestamp) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM " + table() + " WHERE player_uuid = ? AND kit_name = ? AND last_used = ?")) {
            statement.setString(1, playerUuid.toString());
            statement.setString(2, KitCooldown.normalizeKitName(kitName));
            statement.setLong(3, claimedTimestamp);
            statement.executeUpdate();
        }
    }

    @Override
    public void reset(final UUID playerUuid, final String kitName) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM " + table() + " WHERE player_uuid = ? AND kit_name = ?")) {
            statement.setString(1, playerUuid.toString());
            statement.setString(2, KitCooldown.normalizeKitName(kitName));
            statement.executeUpdate();
        }
    }

    @Override
    public void importTimestamp(final UUID playerUuid, final String kitName, final long lastUsed) throws SQLException {
        importTimestamps(Collections.singletonList(new KitCooldownTimestamp(playerUuid, kitName, lastUsed)));
    }

    @Override
    public void importTimestamps(final List<KitCooldownTimestamp> timestamps) throws SQLException {
        if (timestamps.isEmpty()) {
            return;
        }

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("INSERT INTO " + table() + " (player_uuid, kit_name, last_used) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE last_used = GREATEST(last_used, VALUES(last_used))")) {
            for (final KitCooldownTimestamp timestamp : timestamps) {
                statement.setString(1, timestamp.getPlayerUuid().toString());
                statement.setString(2, KitCooldown.normalizeKitName(timestamp.getKitName()));
                statement.setLong(3, timestamp.getLastUsed());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    @Override
    public void close() {
        connectionProvider.close();
    }

    private long getNextUse(final Connection connection, final UUID playerUuid, final String kitName, final double delaySeconds, final long nowMillis) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT last_used FROM " + table() + " WHERE player_uuid = ? AND kit_name = ?")) {
            statement.setString(1, playerUuid.toString());
            statement.setString(2, KitCooldown.normalizeKitName(kitName));
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return KitCooldown.getNextUse(resultSet.getLong("last_used"), delaySeconds, nowMillis);
                }
                return 0L;
            }
        }
    }

    private boolean insertClaim(final Connection connection, final UUID playerUuid, final String kitName, final long nowMillis) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO " + table() + " (player_uuid, kit_name, last_used) VALUES (?, ?, ?)")) {
            statement.setString(1, playerUuid.toString());
            statement.setString(2, KitCooldown.normalizeKitName(kitName));
            statement.setLong(3, nowMillis);
            statement.executeUpdate();
            return true;
        } catch (final SQLIntegrityConstraintViolationException ignored) {
            return false;
        } catch (final SQLException e) {
            if (isDuplicateKey(e)) {
                return false;
            }
            throw e;
        }
    }

    private boolean updateClaim(final Connection connection, final UUID playerUuid, final String kitName, final double delaySeconds, final long nowMillis) throws SQLException {
        final String sql;
        if (delaySeconds < 0d) {
            sql = "UPDATE " + table() + " SET last_used = ? WHERE player_uuid = ? AND kit_name = ? AND (last_used = 0 OR last_used > ?)";
        } else {
            sql = "UPDATE " + table() + " SET last_used = ? WHERE player_uuid = ? AND kit_name = ? AND (last_used = 0 OR last_used > ? OR last_used + ? < ?)";
        }

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, nowMillis);
            statement.setString(2, playerUuid.toString());
            statement.setString(3, KitCooldown.normalizeKitName(kitName));
            statement.setLong(4, nowMillis);
            if (delaySeconds >= 0d) {
                statement.setLong(5, KitCooldown.getDelayMillis(delaySeconds));
                statement.setLong(6, nowMillis);
            }
            return statement.executeUpdate() > 0;
        }
    }

    private void createTable() throws SQLException {
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table() + " ("
                    + "player_uuid CHAR(36) NOT NULL,"
                    + "kit_name VARCHAR(128) NOT NULL,"
                    + "last_used BIGINT NOT NULL,"
                    + "PRIMARY KEY (player_uuid, kit_name)"
                    + ")");
        }
    }

    private Connection getConnection() throws SQLException {
        return connectionProvider.getConnection();
    }

    private String table() {
        return tableName.quoted();
    }

    private boolean isDuplicateKey(final SQLException e) {
        return "23000".equals(e.getSQLState()) || e.getErrorCode() == 1062;
    }
}
