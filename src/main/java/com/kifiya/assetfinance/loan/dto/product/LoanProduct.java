package com.kifiya.assetfinance.loan.dto.product;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.kifiya.assetfinance.common.enums.EmploymentStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a loan product configuration
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanProduct {
	private UUID productId;
	private String name;
	private String description;
	private boolean active;

	// Amount configuration
	private Principal principal;

	// Interest configuration
	private InterestRate interestRate;

	// Duration configuration
	private Duration duration;
	private Duration minDuration;
	private Duration maxDuration;

	// Repayment configuration
	private AmortizationMethod amortizationMethod;
	private String repaymentFrequency; // e.g., "WEEKLY", "MONTHLY"
	private Integer gracePeriodInDays;

	// Charges
	private List<Charge> charges;

	// Eligibility criteria
	private Integer minimumAge;
	private Integer maximumAge;
	private Integer minimumCreditScore;
	private BigDecimal minimumMonthlyIncome;
	private Set<EmploymentStatus> eligibleEmploymentStatuses;
	private Set<String> eligibilityTags;

	// Risk parameters
	private BigDecimal maximumLoanToIncomeRatio;
	private BigDecimal maximumDebtServiceRatio;

	// Processing configuration
	private boolean requiresCollateral;
	private boolean requiresGuarantor;
	private boolean autoApprovalEnabled;
	private BigDecimal autoApprovalMaxAmount;
}
