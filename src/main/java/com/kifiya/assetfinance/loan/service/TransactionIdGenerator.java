package com.kifiya.assetfinance.loan.service;

import java.math.BigDecimal;
import java.util.UUID;

import com.kifiya.assetfinance.loan.enums.TransactionType;

/**
 * Interface for generating deterministic transaction IDs for idempotency
 */
public interface TransactionIdGenerator {

	/**
	 * Generates a deterministic transaction ID for a loan transaction
	 * 
	 * @param loanId
	 *            The loan ID
	 * @param type
	 *            The transaction type
	 * @param amount
	 *            The transaction amount
	 * @return The transaction ID
	 */
	String generateTransactionId(UUID loanId, TransactionType type, BigDecimal amount);

	/**
	 * Generates a deterministic ID for schedule recalculation
	 * 
	 * @param loanId
	 *            The loan ID
	 * @param version
	 *            The schedule version
	 * @param reason
	 *            The recalculation reason
	 * @return The schedule recalculation ID
	 */
	String generateScheduleRecalculationId(UUID loanId, int version, String reason);
}
