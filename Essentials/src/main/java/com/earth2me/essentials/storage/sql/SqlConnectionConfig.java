package com.earth2me.essentials.storage.sql;

public final class SqlConnectionConfig {
    private final String jdbcUrl;
    private final String username;
    private final String password;

    public SqlConnectionConfig(final String jdbcUrl, final String username, final String password) {
        this.jdbcUrl = jdbcUrl != null ? jdbcUrl : "";
        this.username = username != null ? username : "";
        this.password = password != null ? password : "";
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public boolean hasCredentials() {
        return !username.isEmpty() || !password.isEmpty();
    }
}
