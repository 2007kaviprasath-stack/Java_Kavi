
package com.example.bank.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

@Component("db")
public class DatabaseHealthIndicator implements HealthIndicator {

    private final DataSource dataSource;

    @Value("${bank.repository:jpa}")
    private String repositoryMode;

    public DatabaseHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Health health() {

        if ("memory".equalsIgnoreCase(repositoryMode)) {
            return Health.up()
                    .withDetail("repository", "in-memory")
                    .build();
        }

        try (Connection connection = dataSource.getConnection()) {

            String dbName = connection.getMetaData().getDatabaseProductName();
            if (connection.isValid(2)) {
                return Health.up()
                        .withDetail("database", dbName)
                        .withDetail("status", "Connected")
                        .build();
            }

            return Health.down()
                    .withDetail("database", dbName)
                    .withDetail("status", "Connection invalid")
                    .build();

        } catch (Exception e) {

            return Health.down()
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}
