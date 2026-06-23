package com.earth2me.essentials.storage.sql;

import java.sql.SQLException;

public final class SqlTableName {
    private static final String TABLE_NAME_PATTERN = "[A-Za-z0-9_]+";

    private final String name;

    private SqlTableName(final String name) {
        this.name = name;
    }

    public static SqlTableName of(final String name) throws SQLException {
        if (name == null || !name.matches(TABLE_NAME_PATTERN)) {
            throw new SQLException("SQL table names must contain only letters, numbers, and underscores");
        }
        return new SqlTableName(name);
    }

    public String getName() {
        return name;
    }

    public String quoted() {
        return "`" + name + "`";
    }
}
