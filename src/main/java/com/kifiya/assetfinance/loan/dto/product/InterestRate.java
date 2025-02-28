package com.kifiya.assetfinance.loan.dto.product;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents an interest rate configuration for a loan product
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterestRate {
	private BigDecimal rate;
	private BigDecimal minRate;
	private BigDecimal maxRate;
	private boolean isFixed;
	private String rateType; // e.g., "FLAT", "DECLINING_BALANCE"
	private String compoundingFrequency; // e.g., "DAILY", "MONTHLY", "ANNUALLY"
}
