package com.earth2me.essentials.storage.sql;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class SqlTableNameTest {
    @Test
    public void testValidTableNameIsQuotedForMysql() throws Exception {
        assertEquals("`essentials_kit_cooldowns`", SqlTableName.of("essentials_kit_cooldowns").quoted());
    }

    @Test
    public void testInvalidTableNameIsRejected() {
        assertThrows(SQLException.class, () -> SqlTableName.of("essentials-kit-cooldowns"));
    }
}
