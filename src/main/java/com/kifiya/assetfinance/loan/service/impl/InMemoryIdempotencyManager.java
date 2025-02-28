package com.kifiya.assetfinance.loan.service.impl;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.service.IdempotencyManager;

import lombok.extern.slf4j.Slf4j;

/**
 * Simple in-memory implementation of the idempotency manager. Note: In a
 * production environment, this would typically use Redis or a database.
 */
@Slf4j
@Component
public class InMemoryIdempotencyManager implements IdempotencyManager {

	private final Map<String, Boolean> processedOperations = new ConcurrentHashMap<>();

	@Override
	public <T> T executeIdempotently(String idempotencyKey, Supplier<T> operation) {
		if (isProcessed(idempotencyKey)) {
			log.info("Operation with key {} has already been processed", idempotencyKey);
			throw new IllegalStateException("Operation has already been processed: " + idempotencyKey);
		}

		try {
			T result = operation.get();
			markAsProcessed(idempotencyKey);
			return result;
		} catch (Exception e) {
			log.error("Error executing idempotent operation with key {}: {}", idempotencyKey, e.getMessage(), e);
			throw e;
		}
	}

	@Override
	public boolean isProcessed(String idempotencyKey) {
		return processedOperations.containsKey(idempotencyKey);
	}

	@Override
	public void markAsProcessed(String idempotencyKey) {
		processedOperations.put(idempotencyKey, true);
		log.debug("Marked operation with key {} as processed", idempotencyKey);
	}
}
