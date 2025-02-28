package com.kifiya.assetfinance.loan.service;

import java.util.Map;
import java.util.UUID;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityResultDto;
import com.kifiya.assetfinance.loan.dto.LoanApplicationDto;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;

/**
 * Service interface for loan eligibility checks
 */
public interface LoanEligibilityService {

	/**
	 * Checks if a customer is eligible for a loan product
	 *
	 * @param application
	 *            The loan application data
	 * @param product
	 *            The loan product to check eligibility for
	 * @return true if eligible, false otherwise
	 */
	boolean checkEligibility(LoanApplicationDto application, LoanProduct product);

	/**
	 * Checks if a customer is eligible for a loan product using customer profile
	 *
	 * @param profile
	 *            The customer profile data
	 * @param product
	 *            The loan product to check eligibility for
	 * @return true if eligible, false otherwise
	 */
	boolean checkEligibility(CustomerProfileDto profile, LoanProduct product);

	/**
	 * Checks eligibility for all available products
	 *
	 * @param profile
	 *            The customer profile data
	 * @return Map of product IDs to eligibility results (true if eligible)
	 */
	Map<UUID, Boolean> checkEligibilityForAllProducts(CustomerProfileDto profile);

	/**
	 * Checks eligibility with detailed reasons
	 *
	 * @param profile
	 *            The customer profile data
	 * @param productId
	 *            The product ID to check eligibility for
	 * @return Detailed eligibility result with reasons
	 */
	EligibilityResultDto checkEligibilityWithReasons(CustomerProfileDto profile, UUID productId);
}
