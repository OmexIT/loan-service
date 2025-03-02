package com.kifiya.assetfinance.loan.service.eligibility.rules;

import java.util.Set;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.service.eligibility.AbstractEligibilityRule;

/**
 * Rule to check if a customer has at least one of the required eligibility tags
 */
@Component
public class EligibilityTagsRule extends AbstractEligibilityRule {

    @Override
    public String getName() {
        return "Eligibility Tags";
    }

    @Override
    public boolean isApplicable(LoanProduct product) {
        Set<String> eligibilityTags = product.getEligibilityTags();
        return eligibilityTags != null && !eligibilityTags.isEmpty();
    }

    @Override
    protected EligibilityCheckResult doEvaluate(CustomerProfileDto customer, LoanProduct product) {
        Set<String> requiredTags = product.getEligibilityTags();
        Set<String> customerTags = customer.getCustomerTags();

        boolean passed = customerTags != null && !customerTags.isEmpty()
                && customerTags.stream().anyMatch(requiredTags::contains);

        return EligibilityCheckResult.builder()
                .ruleName(getName())
                .passed(passed)
                .failureReason(passed ? null : "Customer does not have any of the required eligibility tags")
                .expectedValue("At least one of: " + requiredTags)
                .actualValue(customerTags != null ? customerTags.toString() : "Not provided")
                .build();
    }
}
