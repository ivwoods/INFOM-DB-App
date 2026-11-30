package com.reeltunes.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Provides connections to the group's ReelTunes MySQL database. */
public final class DBConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/reeltunes_db?serverTimezone=UTC";
    private static final String USER = "root";
    // Set this to the password for your own local MySQL account.
    // Do not commit a real password to the group repository.
    private static final String PASSWORD = "YOUR_MYSQL_PASSWORD";

    private DBConnection() { }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
