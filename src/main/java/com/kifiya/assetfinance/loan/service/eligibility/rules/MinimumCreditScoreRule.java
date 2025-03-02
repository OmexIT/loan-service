package com.kifiya.assetfinance.loan.service.eligibility.rules;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.service.eligibility.AbstractEligibilityRule;

/**
 * Rule to check if a customer meets the minimum credit score requirement
 */
@Component
public class MinimumCreditScoreRule extends AbstractEligibilityRule {

    @Override
    public String getName() {
        return "Credit Score";
    }

    @Override
    public boolean isApplicable(LoanProduct product) {
        return product.getMinimumCreditScore() != null;
    }

    @Override
    protected EligibilityCheckResult doEvaluate(CustomerProfileDto customer, LoanProduct product) {
        Integer minimumCreditScore = product.getMinimumCreditScore();
        Integer customerCreditScore = customer.getCreditScore();
        boolean passed = customerCreditScore != null && customerCreditScore >= minimumCreditScore;

        return EligibilityCheckResult.builder()
                .ruleName(getName())
                .passed(passed)
                .failureReason(passed ? null : "Customer credit score is below the minimum required score")
                .expectedValue(">= " + (minimumCreditScore != null ? minimumCreditScore.toString() : "Not specified"))
                .actualValue(customerCreditScore != null ? customerCreditScore.toString() : "Not provided")
                .build();
    }
}
