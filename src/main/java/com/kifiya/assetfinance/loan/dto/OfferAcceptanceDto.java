package com.kifiya.assetfinance.loan.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for accepting a loan offer
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OfferAcceptanceDto {

	/**
	 * The customer ID
	 */
	@NotNull private UUID customerId;

	/**
	 * The offer ID to accept
	 */
	@NotNull private UUID offerId;

	/**
	 * The preferred disbursement date
	 */
	private LocalDate preferredDisbursementDate;
}
