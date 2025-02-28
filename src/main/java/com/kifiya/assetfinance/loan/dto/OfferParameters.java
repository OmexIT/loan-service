package com.kifiya.assetfinance.loan.dto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Parameters for loan offer calculation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OfferParameters {
	private BigDecimal requestedAmount;
	private Integer preferredTerm;
	private String preferredFrequency;
}
