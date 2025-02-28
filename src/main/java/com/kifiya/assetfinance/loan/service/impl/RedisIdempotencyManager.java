package com.kifiya.assetfinance.loan.service.impl;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import com.kifiya.assetfinance.loan.service.IdempotencyManager;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Redis implementation of the idempotency manager
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "spring.data.redis.enabled", havingValue = "true", matchIfMissing = true)
public class RedisIdempotencyManager implements IdempotencyManager {

	private static final String PROCESSED_KEY_PREFIX = "loan:idempotency:processed:";
	private static final String PROCESSING_KEY_PREFIX = "loan:idempotency:processing:";
	private static final Duration DEFAULT_TTL = Duration.ofDays(30);

	private final RedisTemplate<String, String> redisTemplate;

	@Override
	public boolean isProcessed(String operationId) {
		String key = PROCESSED_KEY_PREFIX + operationId;
		Boolean exists = redisTemplate.hasKey(key);
		return Boolean.TRUE.equals(exists);
	}

	@Override
	public void markAsProcessed(String operationId) {
		markAsProcessed(operationId, DEFAULT_TTL);
	}

	@Override
	public void markAsProcessed(String operationId, Duration ttl) {
		String key = PROCESSED_KEY_PREFIX + operationId;
		redisTemplate.opsForValue().set(key, "1");
		redisTemplate.expire(key, ttl.toMillis(), TimeUnit.MILLISECONDS);
		log.debug("Marked operation {} as processed with TTL {}", operationId, ttl);
	}

	@Override
	public void clearProcessed(String operationId) {
		String key = PROCESSED_KEY_PREFIX + operationId;
		redisTemplate.delete(key);
		log.debug("Cleared processed status for operation {}", operationId);
	}

	@Override
	public boolean startProcessing(String operationId, Duration ttl) {
		String key = PROCESSING_KEY_PREFIX + operationId;
		Boolean success = redisTemplate.opsForValue().setIfAbsent(key, "1", ttl.toMillis(), TimeUnit.MILLISECONDS);
		if (Boolean.TRUE.equals(success)) {
			log.debug("Started processing operation {} with TTL {}", operationId, ttl);
			return true;
		} else {
			log.debug("Operation {} is already being processed", operationId);
			return false;
		}
	}

	@Override
	public void endProcessing(String operationId) {
		String key = PROCESSING_KEY_PREFIX + operationId;
		redisTemplate.delete(key);
		log.debug("Ended processing for operation {}", operationId);
	}

	@Override
	public boolean isProcessing(String operationId) {
		String key = PROCESSING_KEY_PREFIX + operationId;
		Boolean exists = redisTemplate.hasKey(key);
		return Boolean.TRUE.equals(exists);
	}

	@Override
	public <T> T executeIdempotently(String operationId, Supplier<T> operation) {
		if (isProcessed(operationId)) {
			log.debug("Operation {} has already been processed, skipping execution", operationId);
			return null;
		}

		Duration processingTtl = Duration.ofMinutes(5);
		try {
			if (!startProcessing(operationId, processingTtl)) {
				log.debug("Operation {} is already being processed, skipping execution", operationId);
				return null;
			}

			T result = operation.get();
			markAsProcessed(operationId);
			return result;
		} finally {
			endProcessing(operationId);
		}
	}
}
