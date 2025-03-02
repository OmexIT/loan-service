package com.kifiya.assetfinance.loan.service.eligibility;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;

/**
 * Abstract base class for eligibility rules providing common functionality
 */
public abstract class AbstractEligibilityRule implements EligibilityRule {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    /**
     * Template method for rule evaluation
     */
    @Override
    public EligibilityCheckResult evaluate(CustomerProfileDto customer, LoanProduct product) {
        if (!isApplicable(product)) {
            return EligibilityCheckResult.builder()
                    .ruleName(getName())
                    .passed(true)
                    .build();
        }

        EligibilityCheckResult result = doEvaluate(customer, product);
        logResult(result, customer.getCustomerId(), product.getProductId());
        return result;
    }

    /**
     * Logs the result of the eligibility check
     */
    protected void logResult(EligibilityCheckResult result, UUID customerId, UUID productId) {
        if (result.isPassed()) {
            log.debug("Customer {} passed {} check for product {}", customerId, getName(), productId);
        } else {
            log.info("Customer {} failed {} check for product {}. Required: {}, Actual: {}, Reason: {}",
                    customerId, getName(), productId, result.getExpectedValue(), result.getActualValue(),
                    result.getFailureReason());
        }
    }

    /**
     * Concrete rule implementation
     */
    protected abstract EligibilityCheckResult doEvaluate(CustomerProfileDto customer, LoanProduct product);
}
