package com.example.bank.config;

import com.example.bank.AccountRepository;
import com.example.bank.InMemoryAccountRepository;
import com.example.bank.JdbcAccountRepository;
import com.example.bank.jpa.JpaAccountRepositoryAdapter;
import com.example.bank.jpa.repository.AccountJpaRepository;
import com.example.bank.jpa.repository.UserJpaRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RepositoryConfig {

    @Bean
    public AccountRepository accountRepository(
            @Value("${bank.repository:jpa}") String mode,
            AccountJpaRepository accountJpaRepository,
            UserJpaRepository userJpaRepository) {

        if ("memory".equalsIgnoreCase(mode)) {
            return new InMemoryAccountRepository();
        }

        if ("jdbc".equalsIgnoreCase(mode)) {
            return new JdbcAccountRepository();
        }

        if ("jpa".equalsIgnoreCase(mode)) {
            return new JpaAccountRepositoryAdapter(
                    accountJpaRepository,
                    userJpaRepository
            );
        }

        throw new IllegalArgumentException(
                "Unknown repository mode: " + mode
        );
    }
}