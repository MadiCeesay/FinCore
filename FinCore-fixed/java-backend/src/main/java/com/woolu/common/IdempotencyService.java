package com.woolu.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Makes money-moving requests safe to retry. The record is inserted before the action, in the same
 * transaction: a concurrent duplicate blocks on the unique key and rolls back when the first commits,
 * and a later retry gets the stored response instead of moving money twice.
 */
@Service
public class IdempotencyService {

    private final IdempotencyRecordRepository records;
    private final ObjectMapper mapper;

    public IdempotencyService(IdempotencyRecordRepository records, ObjectMapper mapper) {
        this.records = records;
        this.mapper = mapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public <T> T run(UUID memberId, String key, String requestFingerprint, Class<T> type, Supplier<T> action) {
        if (key == null || key.isBlank() || key.length() > 80) {
            throw ApiException.badRequest("INVALID_IDEMPOTENCY_KEY", "Idempotency-Key must be 1 to 80 characters");
        }
        String hash = Hashing.sha256Hex(requestFingerprint);
        Optional<IdempotencyRecord> existing = records.findByMemberIdAndIdemKey(memberId, key);
        if (existing.isPresent()) {
            return replay(existing.get(), hash, type);
        }
        IdempotencyRecord record = records.saveAndFlush(new IdempotencyRecord(memberId, key, hash));
        T result = action.get();
        try {
            record.setResponseJson(mapper.writeValueAsString(result));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not store response", e);
        }
        return result;
    }

    private <T> T replay(IdempotencyRecord record, String hash, Class<T> type) {
        if (!record.getRequestHash().equals(hash)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "IDEMPOTENCY_KEY_REUSED",
                    "This Idempotency-Key was already used for a different request");
        }
        if (record.getResponseJson() == null) {
            throw new ApiException(HttpStatus.CONFLICT, "REQUEST_IN_PROGRESS", "This request is still being processed");
        }
        try {
            return mapper.readValue(record.getResponseJson(), type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not read stored response", e);
        }
    }
}
