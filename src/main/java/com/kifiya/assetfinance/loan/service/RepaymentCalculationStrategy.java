package com.kifiya.assetfinance.loan.service;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.LoanOfferCalculationResult;
import com.kifiya.assetfinance.loan.dto.OfferParameters;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;

/**
 * Strategy interface for calculating loan repayment offers
 */
public interface RepaymentCalculationStrategy {

	/**
	 * Calculate a loan offer based on customer profile, product, and parameters
	 * 
	 * @param profile
	 *            The customer profile
	 * @param product
	 *            The loan product
	 * @param params
	 *            The offer parameters
	 * @return The calculation result
	 */
	LoanOfferCalculationResult calculateOffer(CustomerProfileDto profile, LoanProduct product, OfferParameters params);
}
