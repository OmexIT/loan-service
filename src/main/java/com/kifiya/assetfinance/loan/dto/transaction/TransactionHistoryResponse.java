package com.kifiya.assetfinance.loan.dto.transaction;

import java.math.BigDecimal;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for transaction history queries
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionHistoryResponse {
	private List<LoanTransactionDto> transactions;
	private int pageNumber;
	private int pageSize;
	private long totalElements;
	private int totalPages;
	private boolean hasNext;
	private boolean hasPrevious;
	private TransactionHistoryFilters filters;

	@Builder.Default
	private TransactionSummary summary = new TransactionSummary();

	/**
	 * Summary of transaction totals
	 */
	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class TransactionSummary {
		@Builder.Default
		private BigDecimal totalDisbursed = BigDecimal.ZERO;

		@Builder.Default
		private BigDecimal totalRepaid = BigDecimal.ZERO;

		@Builder.Default
		private BigDecimal totalPrincipalRepaid = BigDecimal.ZERO;

		@Builder.Default
		private BigDecimal totalInterestRepaid = BigDecimal.ZERO;

		@Builder.Default
		private BigDecimal totalFeesRepaid = BigDecimal.ZERO;

		@Builder.Default
		private BigDecimal totalPenaltiesRepaid = BigDecimal.ZERO;

		@Builder.Default
		private BigDecimal totalWaived = BigDecimal.ZERO;

		@Builder.Default
		private BigDecimal totalWrittenOff = BigDecimal.ZERO;

		@Builder.Default
		private BigDecimal totalReversed = BigDecimal.ZERO;
	}
}
