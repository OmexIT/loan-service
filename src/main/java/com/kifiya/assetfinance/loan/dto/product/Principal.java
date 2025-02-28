package com.kifiya.assetfinance.loan.dto.product;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents principal amount configuration for a loan product
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Principal {
	private BigDecimal defaultAmount;
	private BigDecimal minAmount;
	private BigDecimal maxAmount;

	/**
	 * Validates a requested amount against the configured constraints and returns
	 * either the validated amount or the default amount
	 */
	public BigDecimal validateAndDefault(BigDecimal requestedAmount) {
		if (requestedAmount == null) {
			return defaultAmount;
		}

		if (minAmount != null && requestedAmount.compareTo(minAmount) < 0) {
			throw new IllegalArgumentException("Principal amount must be at least " + minAmount);
		}

		if (maxAmount != null && requestedAmount.compareTo(maxAmount) > 0) {
			throw new IllegalArgumentException("Principal amount cannot exceed " + maxAmount);
		}

		return requestedAmount;
	}
}
