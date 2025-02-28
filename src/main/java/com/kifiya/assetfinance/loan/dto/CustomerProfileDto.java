package com.kifiya.assetfinance.loan.dto;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import com.kifiya.assetfinance.common.enums.EmploymentStatus;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for customer profile data used for pre-qualification
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerProfileDto {

	@NotNull(message = "Customer ID is required") private UUID customerId;

	// Customer eligibility information
	private Integer age;
	private Integer creditScore;
	private BigDecimal monthlyIncome;
	private EmploymentStatus employmentStatus;
	private Set<String> customerTags;

	// Loan preferences for pre-qualification
	@NotNull(message = "Requested amount is required") @Min(value = 0, message = "Requested amount must be greater than 0")
	private BigDecimal requestedAmount;

	private Integer preferredTerm;
	private String preferredPaymentFrequency;
}
