package com.kifiya.assetfinance.loan.dto.transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import com.kifiya.assetfinance.loan.enums.TransactionType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for loan transaction data
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanTransactionDto {
	private UUID id;
	private UUID loanId;
	private TransactionType type;
	private Instant transactionDate;
	private BigDecimal amount;
	private BigDecimal principalPortion;
	private BigDecimal interestPortion;
	private BigDecimal feePortion;
	private BigDecimal penaltyPortion;
	private BigDecimal outstandingPrincipal;
	private BigDecimal outstandingInterest;
	private BigDecimal outstandingFees;
	private BigDecimal outstandingPenalties;
	private Set<UUID> affectedRepaymentIds;
	private String notes;
	private boolean reversed;
	private UUID reversalTransactionId;
	private Instant createdAt;
	private String createdBy;
	private Instant lastModifiedAt;
	private String lastModifiedBy;
}
