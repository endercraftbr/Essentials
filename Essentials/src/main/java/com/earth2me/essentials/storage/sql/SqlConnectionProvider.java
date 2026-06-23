package com.earth2me.essentials.storage.sql;

import java.sql.Connection;
import java.sql.SQLException;

public interface SqlConnectionProvider extends AutoCloseable {
    Connection getConnection() throws SQLException;

    @Override
    default void close() {
    }
}
