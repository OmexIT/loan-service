package com.kifiya.assetfinance.loan.service.eligibility;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;

import lombok.RequiredArgsConstructor;

/**
 * Engine for evaluating eligibility rules
 */
@Component
@RequiredArgsConstructor
public class EligibilityRuleEngine {

    private final Logger log = LoggerFactory.getLogger(EligibilityRuleEngine.class);
    private final List<EligibilityRule> rules;

    /**
     * Evaluates all applicable rules for a customer and product
     *
     * @param customer The customer profile data
     * @param product  The loan product to check eligibility for
     * @return List of evaluation results for each applicable rule
     */
    public List<EligibilityCheckResult> evaluateAllRules(CustomerProfileDto customer, LoanProduct product) {
        log.debug("Evaluating all eligibility rules for customer: {}, product: {}",
                customer.getCustomerId(), product.getProductId());

        List<EligibilityCheckResult> results = new ArrayList<>();

        for (EligibilityRule rule : rules) {
            if (rule.isApplicable(product)) {
                EligibilityCheckResult result = rule.evaluate(customer, product);
                results.add(result);
            }
        }

        return results;
    }

    /**
     * Checks if a customer is eligible for a product by evaluating all applicable
     * rules
     *
     * @param customer The customer profile data
     * @param product  The loan product to check eligibility for
     * @return true if all applicable rules pass, false otherwise
     */
    public boolean isEligible(CustomerProfileDto customer, LoanProduct product) {
        List<EligibilityCheckResult> results = evaluateAllRules(customer, product);

        boolean isEligible = results.stream().allMatch(EligibilityCheckResult::isPassed);

        if (isEligible) {
            log.debug("Customer {} is eligible for product {}",
                    customer.getCustomerId(), product.getProductId());
        } else {
            List<String> failedRules = results.stream()
                    .filter(result -> !result.isPassed())
                    .map(EligibilityCheckResult::getRuleName)
                    .collect(Collectors.toList());

            log.info("Customer {} is not eligible for product {}. Failed rules: {}",
                    customer.getCustomerId(), product.getProductId(), failedRules);
        }

        return isEligible;
    }
}
