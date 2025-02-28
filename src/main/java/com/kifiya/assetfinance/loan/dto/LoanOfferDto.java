package com.kifiya.assetfinance.loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for loan offers
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanOfferDto {
	private UUID offerId;
	private UUID productId;
	private String planName;
	private String paymentFrequency;
	private Integer numberOfInstallments;
	private BigDecimal totalCost;
	private BigDecimal repaymentAmount;
	private String serviceFee;
	private String interestRate;
	private LocalDate paymentStartDate;
	private LocalDate expiryDate;

	// Additional fields for UI presentation
	private BigDecimal totalInterest;
	private BigDecimal totalFees;
	private BigDecimal principalAmount;
	private String productDescription;
}
