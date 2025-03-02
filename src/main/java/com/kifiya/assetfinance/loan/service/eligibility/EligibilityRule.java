package com.kifiya.assetfinance.loan.service.eligibility;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;

/**
 * Interface defining the contract for all eligibility rules
 */
public interface EligibilityRule {

    /**
     * Evaluates a customer against a product for this specific rule
     *
     * @param customer The customer profile data
     * @param product  The loan product to check eligibility for
     * @return The result of the eligibility check
     */
    EligibilityCheckResult evaluate(CustomerProfileDto customer, LoanProduct product);

    /**
     * Gets the name of this rule
     *
     * @return The rule name
     */
    String getName();

    /**
     * Determines if this rule is applicable for the given product
     *
     * @param product The loan product to check
     * @return true if this rule should be applied, false otherwise
     */
    boolean isApplicable(LoanProduct product);
}
