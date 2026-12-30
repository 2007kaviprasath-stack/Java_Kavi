package com.example.bank.service;

import com.example.bank.jpa.entity.IdempotencyKeyEntity;
import com.example.bank.jpa.repository.IdempotencyKeyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Persists Idempotency-Key responses for POST /api/transactions/transfer.
 * Store runs inside the caller's transaction so a rollback also rolls back
 * the idempotency record — retries after failure execute fresh.
 */
@Service
public class IdempotencyService {

    private static final long TTL_HOURS = 24;

    private final IdempotencyKeyRepository repo;

    public IdempotencyService(IdempotencyKeyRepository repo) {
        this.repo = repo;
    }

    public Optional<String> find(
            String key,
            String endpoint,
            String requestHash) {

        return repo.findById(key)
                .filter(e -> e.getEndpoint().equals(endpoint))
                .filter(e -> e.getRequestHash().equals(requestHash))
                .filter(e -> e.getExpiresAt().isAfter(LocalDateTime.now()))
                .map(IdempotencyKeyEntity::getResponseJson);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void store(
            String key,
            String endpoint,
            String requestHash,
            String responseJson) {

        IdempotencyKeyEntity entity = new IdempotencyKeyEntity();
        entity.setKeyValue(key);
        entity.setEndpoint(endpoint);
        entity.setRequestHash(requestHash);
        entity.setResponseJson(responseJson);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setExpiresAt(LocalDateTime.now().plusHours(TTL_HOURS));
        repo.save(entity);
    }

    public static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(out.length * 2);
            for (byte b : out) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to hash request payload", e);
        }
    }
}
