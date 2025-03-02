package com.kifiya.assetfinance.loan.service.eligibility.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;

/**
 * Unit tests for the MinimumAgeRule
 */
public class MinimumAgeRuleTest {

    private MinimumAgeRule rule;
    private CustomerProfileDto customer;
    private LoanProduct product;

    @BeforeEach
    public void setUp() {
        rule = new MinimumAgeRule();

        // Set up a test customer
        customer = CustomerProfileDto.builder()
                .customerId(UUID.randomUUID())
                .age(25)
                .build();

        // Set up a test product
        product = LoanProduct.builder()
                .productId(UUID.randomUUID())
                .name("Test Product")
                .minimumAge(18)
                .build();
    }

    @Test
    public void testIsApplicable() {
        // Rule should be applicable when minimumAge is set
        assertTrue(rule.isApplicable(product));

        // Rule should not be applicable when minimumAge is null
        product.setMinimumAge(null);
        assertFalse(rule.isApplicable(product));
    }

    @Test
    public void testEvaluate_CustomerMeetsMinimumAge() {
        // Customer age (25) > minimum age (18)
        EligibilityCheckResult result = rule.evaluate(customer, product);

        assertTrue(result.isPassed());
        assertEquals("Minimum Age", result.getRuleName());
        assertEquals(null, result.getFailureReason());
        assertEquals("18", result.getExpectedValue());
        assertEquals("25", result.getActualValue());
    }

    @Test
    public void testEvaluate_CustomerBelowMinimumAge() {
        // Set customer age below minimum
        customer.setAge(16);

        EligibilityCheckResult result = rule.evaluate(customer, product);

        assertFalse(result.isPassed());
        assertEquals("Minimum Age", result.getRuleName());
        assertEquals("Customer age is below the minimum required age", result.getFailureReason());
        assertEquals("18", result.getExpectedValue());
        assertEquals("16", result.getActualValue());
    }

    @Test
    public void testEvaluate_CustomerAgeNotProvided() {
        // Set customer age to null
        customer.setAge(null);

        EligibilityCheckResult result = rule.evaluate(customer, product);

        assertFalse(result.isPassed());
        assertEquals("Minimum Age", result.getRuleName());
        assertEquals("Customer age is below the minimum required age", result.getFailureReason());
        assertEquals("18", result.getExpectedValue());
        assertEquals("Not provided", result.getActualValue());
    }

    @Test
    public void testEvaluate_RuleNotApplicable() {
        // Set minimum age to null to make rule not applicable
        product.setMinimumAge(null);

        EligibilityCheckResult result = rule.evaluate(customer, product);

        // Rule should pass if not applicable
        assertTrue(result.isPassed());
        assertEquals("Minimum Age", result.getRuleName());
        assertEquals(null, result.getFailureReason());
    }
}
