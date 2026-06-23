package com.earth2me.essentials.storage.sql;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DriverManagerSqlConnectionProvider implements SqlConnectionProvider {
    private final SqlConnectionConfig config;

    public DriverManagerSqlConnectionProvider(final SqlConnectionConfig config) throws SQLException {
        if (config.getJdbcUrl().trim().isEmpty()) {
            throw new SQLException("storage.mysql.jdbc-url must be set before SQL storage can be used");
        }

        this.config = config;
        try {
            Class.forName("org.mariadb.jdbc.Driver");
        } catch (final ClassNotFoundException ignored) {
        }
    }

    @Override
    public Connection getConnection() throws SQLException {
        if (!config.hasCredentials()) {
            return DriverManager.getConnection(config.getJdbcUrl());
        }

        final Properties properties = new Properties();
        properties.setProperty("user", config.getUsername());
        properties.setProperty("password", config.getPassword());
        return DriverManager.getConnection(config.getJdbcUrl(), properties);
    }
}
