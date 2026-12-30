/*
 * Copyright (c) DavideBlade.
 *
 * All Rights Reserved.
 */

package com.gmail.davideblade99.clashofminecrafters.storage;

import com.gmail.davideblade99.clashofminecrafters.util.EnumUtil;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Type of storage for the players' data that can be chosen in config.yml
 */
public enum DatabaseType {
    /** One YAML file for each player */
    YAML,

    /** MySQL database */
    MYSQL,

    /**
     * MariaDB database
     *
     * @since 4.1
     */
    MARIADB;

    /*
    ORACLE("oracle.jdbc.OracleDriver"),
    DERBY("org.apache.derby.jdbc.ClientDriver"),
    DB2("com.ibm.db2.jcc.DB2Driver"),
    POSTGRESQL("org.postgresql.Driver"),
    SQLITE("org.sqlite.JDBC"),
    SQLSERVER("com.microsoft.sqlserver.jdbc.SQLServerDriver"),
    SYBASE("sybase.jdbc.sqlanywhere.IDriver");
    */

    /**
     * Finds the storage with the given name
     *
     * @param name Name of the storage (e.g., "MySQL"). Uppercase and lowercase letters are equivalent.
     *
     * @return The storage, or {@code null} if none has this name
     *
     * @since 4.1
     */
    @Nullable
    public static DatabaseType matchType(@Nonnull final String name) {
        return EnumUtil.getEnumIgnoreCase(name, DatabaseType.class, null);
    }
}