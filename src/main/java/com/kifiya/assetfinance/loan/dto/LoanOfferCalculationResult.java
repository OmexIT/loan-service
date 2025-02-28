package com.kifiya.assetfinance.loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result of a loan offer calculation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanOfferCalculationResult {
	private String paymentFrequency;
	private Integer numberOfInstallments;
	private BigDecimal totalCost;
	private BigDecimal repaymentAmount;
	private BigDecimal serviceFeePercentage;
	private BigDecimal interestRatePercentage;
	private LocalDate paymentStartDate;

	// Detailed breakdown
	private BigDecimal principalAmount;
	private BigDecimal totalInterest;
	private BigDecimal totalFees;
}
