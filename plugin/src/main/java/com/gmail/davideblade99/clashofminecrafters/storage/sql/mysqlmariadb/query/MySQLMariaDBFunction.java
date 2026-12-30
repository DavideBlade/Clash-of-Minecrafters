package com.gmail.davideblade99.clashofminecrafters.storage.sql.mysqlmariadb.query;

import javax.annotation.Nonnull;

/**
 * Mathematical functions of MySQL and MariaDB
 */
public enum MySQLMariaDBFunction {
    RAND("RAND()"),
    ABS("ABS()"),
    CEIL("CEIL()"),
    FLOOR("FLOOR()"),
    ROUND("ROUND()");

    private final String function;

    MySQLMariaDBFunction(@Nonnull final String function) {
        this.function = function;
    }

    @Override
    public String toString() {
        return function;
    }
}
