package com.kifiya.assetfinance.loan.service;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * Interface for managing idempotent operations
 */
public interface IdempotencyManager {

	/**
	 * Executes an operation idempotently
	 * 
	 * @param <T>
	 *            The return type
	 * @param idempotencyKey
	 *            The idempotency key
	 * @param operation
	 *            The operation to execute
	 * @return The result of the operation
	 */
	<T> T executeIdempotently(String idempotencyKey, Supplier<T> operation);

	/**
	 * Checks if an operation has already been processed
	 * 
	 * @param idempotencyKey
	 *            The idempotency key
	 * @return true if the operation has already been processed
	 */
	boolean isProcessed(String idempotencyKey);

	/**
	 * Marks an operation as processed
	 * 
	 * @param idempotencyKey
	 *            The idempotency key
	 */
	void markAsProcessed(String idempotencyKey);

	/**
	 * Marks an operation as processed with a specific TTL
	 * 
	 * @param idempotencyKey
	 *            The idempotency key
	 * @param ttl
	 *            The time-to-live for the key
	 */
	default void markAsProcessed(String idempotencyKey, Duration ttl) {
		markAsProcessed(idempotencyKey);
	}

	/**
	 * Clears the processed status of an operation
	 * 
	 * @param idempotencyKey
	 *            The idempotency key
	 */
	default void clearProcessed(String idempotencyKey) {
		// Default implementation does nothing
	}

	/**
	 * Starts processing an operation with a specific TTL
	 * 
	 * @param idempotencyKey
	 *            The idempotency key
	 * @param ttl
	 *            The time-to-live for the key
	 * @return true if processing was started, false if already processing
	 */
	default boolean startProcessing(String idempotencyKey, Duration ttl) {
		return true;
	}

	/**
	 * Ends processing of an operation
	 * 
	 * @param idempotencyKey
	 *            The idempotency key
	 */
	default void endProcessing(String idempotencyKey) {
		// Default implementation does nothing
	}

	/**
	 * Checks if an operation is currently being processed
	 * 
	 * @param idempotencyKey
	 *            The idempotency key
	 * @return true if the operation is being processed
	 */
	default boolean isProcessing(String idempotencyKey) {
		return false;
	}
}
