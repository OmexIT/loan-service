package com.kifiya.assetfinance.loan.service.eligibility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;

/**
 * Unit tests for the EligibilityRuleEngine
 */
@ExtendWith(MockitoExtension.class)
public class EligibilityRuleEngineTest {

    @Mock
    private EligibilityRule rule1;

    @Mock
    private EligibilityRule rule2;

    private EligibilityRuleEngine ruleEngine;
    private CustomerProfileDto customer;
    private LoanProduct product;

    @BeforeEach
    public void setUp() {
        // Initialize rule engine with mocked rules
        ruleEngine = new EligibilityRuleEngine(Arrays.asList(rule1, rule2));

        // Set up test data
        customer = CustomerProfileDto.builder()
                .customerId(UUID.randomUUID())
                .build();

        product = LoanProduct.builder()
                .productId(UUID.randomUUID())
                .name("Test Product")
                .build();

        // Set up rule1 to be applicable and pass
        when(rule1.getName()).thenReturn("Rule 1");
        when(rule1.isApplicable(any(LoanProduct.class))).thenReturn(true);
        when(rule1.evaluate(any(CustomerProfileDto.class), any(LoanProduct.class)))
                .thenReturn(EligibilityCheckResult.builder()
                        .ruleName("Rule 1")
                        .passed(true)
                        .build());

        // Set up rule2 to be applicable and pass
        when(rule2.getName()).thenReturn("Rule 2");
        when(rule2.isApplicable(any(LoanProduct.class))).thenReturn(true);
        when(rule2.evaluate(any(CustomerProfileDto.class), any(LoanProduct.class)))
                .thenReturn(EligibilityCheckResult.builder()
                        .ruleName("Rule 2")
                        .passed(true)
                        .build());
    }

    @Test
    public void testEvaluateAllRules() {
        List<EligibilityCheckResult> results = ruleEngine.evaluateAllRules(customer, product);

        // Should have results for both rules
        assertEquals(2, results.size());
        assertEquals("Rule 1", results.get(0).getRuleName());
        assertEquals("Rule 2", results.get(1).getRuleName());
    }

    @Test
    public void testIsEligible_AllRulesPass() {
        boolean isEligible = ruleEngine.isEligible(customer, product);

        // All rules pass, so customer should be eligible
        assertTrue(isEligible);
    }

    @Test
    public void testIsEligible_OneRuleFails() {
        // Make rule2 fail
        when(rule2.evaluate(any(CustomerProfileDto.class), any(LoanProduct.class)))
                .thenReturn(EligibilityCheckResult.builder()
                        .ruleName("Rule 2")
                        .passed(false)
                        .failureReason("Test failure reason")
                        .build());

        boolean isEligible = ruleEngine.isEligible(customer, product);

        // One rule fails, so customer should not be eligible
        assertFalse(isEligible);
    }

    @Test
    public void testIsEligible_RuleNotApplicable() {
        // Make rule2 not applicable
        when(rule2.isApplicable(any(LoanProduct.class))).thenReturn(false);

        List<EligibilityCheckResult> results = ruleEngine.evaluateAllRules(customer, product);

        // Should only have result for rule1
        assertEquals(1, results.size());
        assertEquals("Rule 1", results.get(0).getRuleName());

        // Customer should be eligible since the only applicable rule passes
        assertTrue(ruleEngine.isEligible(customer, product));
    }

    @Test
    public void testIsEligible_NoApplicableRules() {
        // Make both rules not applicable
        when(rule1.isApplicable(any(LoanProduct.class))).thenReturn(false);
        when(rule2.isApplicable(any(LoanProduct.class))).thenReturn(false);

        List<EligibilityCheckResult> results = ruleEngine.evaluateAllRules(customer, product);

        // Should have no results
        assertEquals(0, results.size());

        // Customer should be eligible since there are no applicable rules
        assertTrue(ruleEngine.isEligible(customer, product));
    }
}
