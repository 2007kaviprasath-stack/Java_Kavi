package com.example.bank;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConfig {

    private static final String URL = System.getenv()
            .getOrDefault(
                "BANK_DB_URL",
                "jdbc:mysql://localhost:3306/bank?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"
            );

    private static final String USER = System.getenv()
            .getOrDefault("BANK_DB_USER", "root");

    private static final String PASSWORD = System.getenv()
            .getOrDefault("BANK_DB_PASSWORD", "");

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}