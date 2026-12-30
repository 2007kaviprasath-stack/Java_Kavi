
package com.example.bank.config;

import com.example.bank.DatabaseConfig;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.sql.Connection;

@Component("db")
public class DatabaseHealthIndicator implements HealthIndicator {

    @Value("${bank.repository:jdbc}")
    private String repositoryMode;

    @Override
    public Health health() {

        if ("memory".equalsIgnoreCase(repositoryMode)) {
            return Health.up()
                    .withDetail("repository", "in-memory")
                    .build();
        }

        try (Connection connection = DatabaseConfig.getConnection()) {

            if (connection.isValid(2)) {
                return Health.up()
                        .withDetail("database", "MySQL")
                        .withDetail("status", "Connected")
                        .build();
            }

            return Health.down()
                    .withDetail("database", "MySQL")
                    .withDetail("status", "Connection invalid")
                    .build();

        } catch (Exception e) {

            return Health.down()
                    .withDetail("database", "MySQL")
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}
