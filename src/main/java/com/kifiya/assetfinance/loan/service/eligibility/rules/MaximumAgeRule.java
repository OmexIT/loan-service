package com.kifiya.assetfinance.loan.service.eligibility.rules;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.service.eligibility.AbstractEligibilityRule;

/**
 * Rule to check if a customer meets the maximum age requirement
 */
@Component
public class MaximumAgeRule extends AbstractEligibilityRule {

    @Override
    public String getName() {
        return "Maximum Age";
    }

    @Override
    public boolean isApplicable(LoanProduct product) {
        return product.getMaximumAge() != null;
    }

    @Override
    protected EligibilityCheckResult doEvaluate(CustomerProfileDto customer, LoanProduct product) {
        Integer maximumAge = product.getMaximumAge();
        Integer customerAge = customer.getAge();
        boolean passed = customerAge != null && customerAge <= maximumAge;

        return EligibilityCheckResult.builder()
                .ruleName(getName())
                .passed(passed)
                .failureReason(passed ? null : "Customer age is above the maximum allowed age")
                .expectedValue("<= " + (maximumAge != null ? maximumAge.toString() : "Not specified"))
                .actualValue(customerAge != null ? customerAge.toString() : "Not provided")
                .build();
    }
}
