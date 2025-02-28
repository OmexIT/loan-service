package com.kifiya.assetfinance.loan.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.kifiya.assetfinance.loan.dto.transaction.CreateTransactionRequest;
import com.kifiya.assetfinance.loan.dto.transaction.LoanTransactionDto;
import com.kifiya.assetfinance.loan.dto.transaction.TransactionHistoryFilters;
import com.kifiya.assetfinance.loan.dto.transaction.TransactionHistoryResponse;
import com.kifiya.assetfinance.loan.enums.TransactionType;

/**
 * Service interface for managing loan transactions
 */
public interface LoanTransactionService {

	/**
	 * Creates a new transaction
	 */
	LoanTransactionDto createTransaction(CreateTransactionRequest request);

	/**
	 * Reverses an existing transaction
	 */
	LoanTransactionDto reverseTransaction(UUID transactionId, String notes);

	/**
	 * Gets a transaction by ID
	 */
	LoanTransactionDto getTransactionById(UUID transactionId);

	/**
	 * Gets transactions by type for a loan
	 */
	List<LoanTransactionDto> getTransactionsByType(UUID loanId, TransactionType type);

	/**
	 * Gets transactions within a date range for a loan
	 */
	List<LoanTransactionDto> getTransactionsByDateRange(UUID loanId, Instant startDate, Instant endDate);

	/**
	 * Gets transactions that affected a specific repayment
	 */
	List<LoanTransactionDto> getTransactionsByRepaymentId(UUID repaymentId);

	/**
	 * Gets paginated transaction history with filters
	 */
	TransactionHistoryResponse getTransactionHistory(UUID loanId, TransactionHistoryFilters filters, int page,
			int size);

	/**
	 * Updates running balances for a transaction
	 */
	void updateTransactionBalances(UUID transactionId);

	/**
	 * Validates a transaction request
	 */
	void validateTransaction(CreateTransactionRequest request);
}
