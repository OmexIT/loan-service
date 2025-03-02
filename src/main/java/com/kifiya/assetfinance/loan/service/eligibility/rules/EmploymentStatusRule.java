package com.kifiya.assetfinance.loan.service.eligibility.rules;

import java.util.Set;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.common.enums.EmploymentStatus;
import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.service.eligibility.AbstractEligibilityRule;

/**
 * Rule to check if a customer's employment status is eligible for the product
 */
@Component
public class EmploymentStatusRule extends AbstractEligibilityRule {

    @Override
    public String getName() {
        return "Employment Status";
    }

    @Override
    public boolean isApplicable(LoanProduct product) {
        Set<EmploymentStatus> eligibleStatuses = product.getEligibleEmploymentStatuses();
        return eligibleStatuses != null && !eligibleStatuses.isEmpty();
    }

    @Override
    protected EligibilityCheckResult doEvaluate(CustomerProfileDto customer, LoanProduct product) {
        Set<EmploymentStatus> eligibleStatuses = product.getEligibleEmploymentStatuses();
        EmploymentStatus customerStatus = customer.getEmploymentStatus();
        boolean passed = customerStatus != null && eligibleStatuses.contains(customerStatus);

        return EligibilityCheckResult.builder()
                .ruleName(getName())
                .passed(passed)
                .failureReason(passed ? null : "Customer employment status is not eligible for this product")
                .expectedValue("One of: " + eligibleStatuses)
                .actualValue(customerStatus != null ? customerStatus.toString() : "Not provided")
                .build();
    }
}
