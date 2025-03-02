package com.kifiya.assetfinance.loan.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kifiya.assetfinance.loan.config.LoanProductConfigProperties;
import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.EligibilityCheckResult;
import com.kifiya.assetfinance.loan.dto.EligibilityResultDto;
import com.kifiya.assetfinance.loan.dto.LoanApplicationDto;
import com.kifiya.assetfinance.loan.dto.LoanApplicationMapper;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.service.eligibility.EligibilityRuleEngine;

/**
 * Unit tests for the LoanEligibilityServiceImpl
 */
@ExtendWith(MockitoExtension.class)
public class LoanEligibilityServiceImplTest {

    @Mock
    private LoanProductConfigProperties loanProductConfig;

    @Mock
    private EligibilityRuleEngine ruleEngine;

    @Mock
    private LoanApplicationMapper applicationMapper;

    @InjectMocks
    private LoanEligibilityServiceImpl eligibilityService;

    private CustomerProfileDto customerProfile;
    private LoanApplicationDto loanApplication;
    private LoanProduct product;
    private UUID productId;

    @BeforeEach
    public void setUp() {
        productId = UUID.randomUUID();

        // Set up customer profile
        customerProfile = CustomerProfileDto.builder()
                .customerId(UUID.randomUUID())
                .age(30)
                .creditScore(700)
                .monthlyIncome(BigDecimal.valueOf(5000))
                .build();

        // Set up loan application
        loanApplication = LoanApplicationDto.builder()
                .customerId(customerProfile.getCustomerId())
                .productId(productId)
                .age(customerProfile.getAge())
                .creditScore(customerProfile.getCreditScore())
                .monthlyIncome(customerProfile.getMonthlyIncome())
                .build();

        // Set up product
        product = LoanProduct.builder()
                .productId(productId)
                .name("Test Product")
                .active(true)
                .build();

        // Set up mapper
        when(applicationMapper.toCustomerProfile(loanApplication)).thenReturn(customerProfile);
    }

    @Test
    public void testCheckEligibility_WithLoanApplication_Eligible() {
        // Set up rule engine to return eligible
        when(ruleEngine.isEligible(customerProfile, product)).thenReturn(true);

        // Test
        boolean result = eligibilityService.checkEligibility(loanApplication, product);

        // Verify
        assertTrue(result);
        verify(applicationMapper).toCustomerProfile(loanApplication);
        verify(ruleEngine).isEligible(customerProfile, product);
    }

    @Test
    public void testCheckEligibility_WithLoanApplication_NotEligible() {
        // Set up rule engine to return not eligible
        when(ruleEngine.isEligible(customerProfile, product)).thenReturn(false);

        // Test
        boolean result = eligibilityService.checkEligibility(loanApplication, product);

        // Verify
        assertFalse(result);
        verify(applicationMapper).toCustomerProfile(loanApplication);
        verify(ruleEngine).isEligible(customerProfile, product);
    }

    @Test
    public void testCheckEligibility_WithCustomerProfile_Eligible() {
        // Set up rule engine to return eligible
        when(ruleEngine.isEligible(customerProfile, product)).thenReturn(true);

        // Test
        boolean result = eligibilityService.checkEligibility(customerProfile, product);

        // Verify
        assertTrue(result);
        verify(ruleEngine).isEligible(customerProfile, product);
    }

    @Test
    public void testCheckEligibilityForAllProducts() {
        // Set up products
        Map<UUID, LoanProduct> products = new HashMap<>();
        UUID product1Id = UUID.randomUUID();
        UUID product2Id = UUID.randomUUID();

        LoanProduct product1 = LoanProduct.builder()
                .productId(product1Id)
                .name("Product 1")
                .active(true)
                .build();

        LoanProduct product2 = LoanProduct.builder()
                .productId(product2Id)
                .name("Product 2")
                .active(true)
                .build();

        LoanProduct inactiveProduct = LoanProduct.builder()
                .productId(UUID.randomUUID())
                .name("Inactive Product")
                .active(false)
                .build();

        products.put(product1Id, product1);
        products.put(product2Id, product2);
        products.put(UUID.randomUUID(), inactiveProduct);

        when(loanProductConfig.getProducts()).thenReturn(products);
        when(ruleEngine.isEligible(customerProfile, product1)).thenReturn(true);
        when(ruleEngine.isEligible(customerProfile, product2)).thenReturn(false);

        // Test
        Map<UUID, Boolean> results = eligibilityService.checkEligibilityForAllProducts(customerProfile);

        // Verify
        assertEquals(2, results.size());
        assertTrue(results.get(product1Id));
        assertFalse(results.get(product2Id));
    }

    @Test
    public void testCheckEligibilityWithReasons() {
        // Set up rule results
        List<EligibilityCheckResult> ruleResults = new ArrayList<>();
        ruleResults.add(EligibilityCheckResult.builder()
                .ruleName("Rule 1")
                .passed(true)
                .build());
        ruleResults.add(EligibilityCheckResult.builder()
                .ruleName("Rule 2")
                .passed(false)
                .failureReason("Test failure reason")
                .expectedValue("Expected")
                .actualValue("Actual")
                .build());

        when(loanProductConfig.getProductById(productId)).thenReturn(product);
        when(ruleEngine.evaluateAllRules(customerProfile, product)).thenReturn(ruleResults);

        // Test
        EligibilityResultDto result = eligibilityService.checkEligibilityWithReasons(customerProfile, productId);

        // Verify
        assertEquals(productId, result.getProductId());
        assertEquals(product.getName(), result.getProductName());
        assertFalse(result.isEligible());
        assertEquals(2, result.getCheckResults().size());

        // First rule passed
        assertTrue(result.getCheckResults().get(0).isPassed());
        assertEquals("Rule 1", result.getCheckResults().get(0).getCheckName());

        // Second rule failed
        assertFalse(result.getCheckResults().get(1).isPassed());
        assertEquals("Rule 2", result.getCheckResults().get(1).getCheckName());
        assertEquals("Test failure reason", result.getCheckResults().get(1).getReason());
        assertEquals("Expected", result.getCheckResults().get(1).getRequiredValue());
        assertEquals("Actual", result.getCheckResults().get(1).getActualValue());
    }
}
