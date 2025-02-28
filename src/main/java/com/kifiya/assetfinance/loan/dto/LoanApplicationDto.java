package com.kifiya.assetfinance.loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data transfer object for loan application
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanApplicationDto {
	private UUID customerId;
	private UUID productId;
	private BigDecimal principalAmount;
	private Integer termInDays;
	private LocalDate preferredDisbursementDate;

	// Customer eligibility information
	private Integer age;
	private Integer creditScore;
	private BigDecimal monthlyIncome;
	private String employmentStatus;
	private Set<String> customerTags;

	// Flag to indicate if this application is from an offer acceptance
	@Builder.Default
	private boolean fromOfferAcceptance = false;
}
