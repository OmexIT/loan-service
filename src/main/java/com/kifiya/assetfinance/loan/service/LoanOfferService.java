package com.kifiya.assetfinance.loan.service;

import java.util.List;
import java.util.UUID;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.LoanDetailsDto;
import com.kifiya.assetfinance.loan.dto.LoanOfferDto;
import com.kifiya.assetfinance.loan.dto.OfferAcceptanceDto;
import com.kifiya.assetfinance.loan.enums.OfferInvalidationReason;

/**
 * Service interface for loan offers
 */
public interface LoanOfferService {

	/**
	 * Generate offers for a customer based on their profile
	 * 
	 * @param customerProfile
	 *            The customer profile data
	 * @return A list of loan offers
	 */
	List<LoanOfferDto> generateOffersForCustomer(CustomerProfileDto customerProfile);

	/**
	 * Get active offers for a customer
	 * 
	 * @param customerId
	 *            The customer ID
	 * @return A list of active loan offers
	 */
	List<LoanOfferDto> getActiveOffersForCustomer(UUID customerId);

	/**
	 * Accept an offer and convert to loan application
	 * 
	 * @param customerId
	 *            The customer ID
	 * @param offerId
	 *            The offer ID
	 * @param acceptanceDetails
	 *            Additional details for the acceptance
	 * @return The created loan details
	 */
	LoanDetailsDto acceptOffer(UUID customerId, UUID offerId, OfferAcceptanceDto acceptanceDetails);

	/**
	 * Invalidate offers for a customer
	 * 
	 * @param customerId
	 *            The customer ID
	 * @param reason
	 *            The reason for invalidation
	 */
	void invalidateOffers(UUID customerId, OfferInvalidationReason reason);
}
