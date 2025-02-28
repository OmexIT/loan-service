package com.kifiya.assetfinance.loan.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.kifiya.assetfinance.loan.enums.OfferStatus;
import com.kifiya.assetfinance.loan.model.LoanOffer;

/**
 * Repository interface for loan offers
 */
public interface LoanOfferRepository {

	/**
	 * Save a loan offer
	 * 
	 * @param offer
	 *            The offer to save
	 */
	void save(LoanOffer offer);

	/**
	 * Find a loan offer by ID
	 * 
	 * @param id
	 *            The offer ID
	 * @return The offer if found
	 */
	Optional<LoanOffer> findById(UUID id);

	/**
	 * Find a loan offer by ID and customer ID
	 * 
	 * @param id
	 *            The offer ID
	 * @param customerId
	 *            The customer ID
	 * @return The offer if found
	 */
	Optional<LoanOffer> findByIdAndCustomerId(UUID id, UUID customerId);

	/**
	 * Find all loan offers for a customer with a specific status
	 * 
	 * @param customerId
	 *            The customer ID
	 * @param status
	 *            The offer status
	 * @return A list of matching offers
	 */
	List<LoanOffer> findByCustomerIdAndStatus(UUID customerId, OfferStatus status);

	/**
	 * Delete a loan offer by ID
	 * 
	 * @param id
	 *            The offer ID
	 */
	void deleteById(UUID id);
}
