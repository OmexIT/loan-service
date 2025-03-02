package com.kifiya.assetfinance.loan.service.eligibility.rules;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.service.eligibility.AbstractEligibilityRule;

/**
 * Rule to check if a customer meets the minimum monthly income requirement
 */
@Component
public class MinimumMonthlyIncomeRule extends AbstractEligibilityRule {

    @Override
    public String getName() {
        return "Monthly Income";
    }

    @Override
    public boolean isApplicable(LoanProduct product) {
        return product.getMinimumMonthlyIncome() != null;
    }

    @Override
    protected EligibilityCheckResult doEvaluate(CustomerProfileDto customer, LoanProduct product) {
        BigDecimal minimumMonthlyIncome = product.getMinimumMonthlyIncome();
        BigDecimal customerMonthlyIncome = customer.getMonthlyIncome();
        boolean passed = customerMonthlyIncome != null && customerMonthlyIncome.compareTo(minimumMonthlyIncome) >= 0;

        return EligibilityCheckResult.builder()
                .ruleName(getName())
                .passed(passed)
                .failureReason(passed ? null : "Customer monthly income is below the minimum required income")
                .expectedValue(
                        ">= " + (minimumMonthlyIncome != null ? minimumMonthlyIncome.toString() : "Not specified"))
                .actualValue(customerMonthlyIncome != null ? customerMonthlyIncome.toString() : "Not provided")
                .build();
    }
}
