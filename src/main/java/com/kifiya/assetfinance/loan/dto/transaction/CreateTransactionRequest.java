package com.kifiya.assetfinance.loan.dto.transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import com.kifiya.assetfinance.loan.enums.TransactionType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for creating a loan transaction
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTransactionRequest {
	private UUID loanId;

	@NotNull(message = "Transaction type is required") private TransactionType type;

	private Instant transactionDate;

	@NotNull(message = "Transaction amount is required") @Positive(message = "Transaction amount must be positive") private BigDecimal amount;

	@Positive(message = "Principal portion must be positive") private BigDecimal principalPortion;

	@Positive(message = "Interest portion must be positive") private BigDecimal interestPortion;

	@Positive(message = "Fee portion must be positive") private BigDecimal feePortion;

	@Positive(message = "Penalty portion must be positive") private BigDecimal penaltyPortion;

	private Set<UUID> affectedRepaymentIds;

	private String notes;

	private String idempotencyKey;
}
