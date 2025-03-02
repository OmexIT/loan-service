package com.kifiya.assetfinance.loan.service.eligibility.rules;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.service.eligibility.AbstractEligibilityRule;

/**
 * Rule to check if a customer meets the minimum age requirement
 */
@Component
public class MinimumAgeRule extends AbstractEligibilityRule {

    @Override
    public String getName() {
        return "Minimum Age";
    }

    @Override
    public boolean isApplicable(LoanProduct product) {
        return product.getMinimumAge() != null;
    }

    @Override
    protected EligibilityCheckResult doEvaluate(CustomerProfileDto customer, LoanProduct product) {
        Integer minimumAge = product.getMinimumAge();
        Integer customerAge = customer.getAge();
        boolean passed = customerAge != null && customerAge >= minimumAge;

        return EligibilityCheckResult.builder()
                .ruleName(getName())
                .passed(passed)
                .failureReason(passed ? null : "Customer age is below the minimum required age")
                .expectedValue(minimumAge != null ? minimumAge.toString() : "Not specified")
                .actualValue(customerAge != null ? customerAge.toString() : "Not provided")
                .build();
    }
}
