package com.kifiya.assetfinance.loan.service.validation;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.kifiya.assetfinance.loan.enums.ChargeTime;
import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;

public class ChargeTypeFeeMethodValidatorTest {

    private ChargeTypeFeeMethodValidator validator;

    @BeforeEach
    public void setUp() {
        validator = new ChargeTypeFeeMethodValidator();
    }

    @Test
    public void testDisbursementChargeValidation() {
        // Disbursement charges can use UPFRONT_DEDUCTION, CAPITALIZATION, or
        // SEPARATE_PAYMENT
        assertTrue(validator.isValid(ChargeTime.DISBURSEMENT, FeeApplicationMethod.UPFRONT_DEDUCTION));
        assertTrue(validator.isValid(ChargeTime.DISBURSEMENT, FeeApplicationMethod.CAPITALIZATION));
        assertTrue(validator.isValid(ChargeTime.DISBURSEMENT, FeeApplicationMethod.SEPARATE_PAYMENT));
        assertFalse(validator.isValid(ChargeTime.DISBURSEMENT, FeeApplicationMethod.AMORTIZATION));

        // Verify allowed methods
        Set<FeeApplicationMethod> allowedMethods = validator.getAllowedMethods(ChargeTime.DISBURSEMENT);
        assertEquals(3, allowedMethods.size());
        assertTrue(allowedMethods.contains(FeeApplicationMethod.UPFRONT_DEDUCTION));
        assertTrue(allowedMethods.contains(FeeApplicationMethod.CAPITALIZATION));
        assertTrue(allowedMethods.contains(FeeApplicationMethod.SEPARATE_PAYMENT));
    }

    @Test
    public void testInstallmentChargeValidation() {
        // Installment charges can only use AMORTIZATION
        assertTrue(validator.isValid(ChargeTime.INSTALLMENT, FeeApplicationMethod.AMORTIZATION));
        assertFalse(validator.isValid(ChargeTime.INSTALLMENT, FeeApplicationMethod.UPFRONT_DEDUCTION));
        assertFalse(validator.isValid(ChargeTime.INSTALLMENT, FeeApplicationMethod.CAPITALIZATION));
        assertFalse(validator.isValid(ChargeTime.INSTALLMENT, FeeApplicationMethod.SEPARATE_PAYMENT));

        // Verify allowed methods
        Set<FeeApplicationMethod> allowedMethods = validator.getAllowedMethods(ChargeTime.INSTALLMENT);
        assertEquals(1, allowedMethods.size());
        assertTrue(allowedMethods.contains(FeeApplicationMethod.AMORTIZATION));
    }

    @Test
    public void testSpecifiedDueDateChargeValidation() {
        // Specified due date charges can only use SEPARATE_PAYMENT
        assertTrue(validator.isValid(ChargeTime.SPECIFIED_DUE_DATE, FeeApplicationMethod.SEPARATE_PAYMENT));
        assertFalse(validator.isValid(ChargeTime.SPECIFIED_DUE_DATE, FeeApplicationMethod.UPFRONT_DEDUCTION));
        assertFalse(validator.isValid(ChargeTime.SPECIFIED_DUE_DATE, FeeApplicationMethod.CAPITALIZATION));
        assertFalse(validator.isValid(ChargeTime.SPECIFIED_DUE_DATE, FeeApplicationMethod.AMORTIZATION));

        // Verify allowed methods
        Set<FeeApplicationMethod> allowedMethods = validator.getAllowedMethods(ChargeTime.SPECIFIED_DUE_DATE);
        assertEquals(1, allowedMethods.size());
        assertTrue(allowedMethods.contains(FeeApplicationMethod.SEPARATE_PAYMENT));
    }

    @Test
    public void testOverdueInstallmentChargeValidation() {
        // Overdue installment charges can only use SEPARATE_PAYMENT
        assertTrue(validator.isValid(ChargeTime.OVERDUE_INSTALLMENT, FeeApplicationMethod.SEPARATE_PAYMENT));
        assertFalse(validator.isValid(ChargeTime.OVERDUE_INSTALLMENT, FeeApplicationMethod.UPFRONT_DEDUCTION));
        assertFalse(validator.isValid(ChargeTime.OVERDUE_INSTALLMENT, FeeApplicationMethod.CAPITALIZATION));
        assertFalse(validator.isValid(ChargeTime.OVERDUE_INSTALLMENT, FeeApplicationMethod.AMORTIZATION));

        // Verify allowed methods
        Set<FeeApplicationMethod> allowedMethods = validator.getAllowedMethods(ChargeTime.OVERDUE_INSTALLMENT);
        assertEquals(1, allowedMethods.size());
        assertTrue(allowedMethods.contains(FeeApplicationMethod.SEPARATE_PAYMENT));
    }

    @Test
    public void testOverdueMaturityChargeValidation() {
        // Overdue maturity charges can only use SEPARATE_PAYMENT
        assertTrue(validator.isValid(ChargeTime.OVERDUE_MATURITY, FeeApplicationMethod.SEPARATE_PAYMENT));
        assertFalse(validator.isValid(ChargeTime.OVERDUE_MATURITY, FeeApplicationMethod.UPFRONT_DEDUCTION));
        assertFalse(validator.isValid(ChargeTime.OVERDUE_MATURITY, FeeApplicationMethod.CAPITALIZATION));
        assertFalse(validator.isValid(ChargeTime.OVERDUE_MATURITY, FeeApplicationMethod.AMORTIZATION));

        // Verify allowed methods
        Set<FeeApplicationMethod> allowedMethods = validator.getAllowedMethods(ChargeTime.OVERDUE_MATURITY);
        assertEquals(1, allowedMethods.size());
        assertTrue(allowedMethods.contains(FeeApplicationMethod.SEPARATE_PAYMENT));
    }

    @Test
    public void testGetDefaultMethod() {
        // Default method for disbursement should be UPFRONT_DEDUCTION (first in the
        // set)
        assertEquals(FeeApplicationMethod.UPFRONT_DEDUCTION, validator.getDefaultMethod(ChargeTime.DISBURSEMENT));

        // Default method for installment should be AMORTIZATION (only one in the set)
        assertEquals(FeeApplicationMethod.AMORTIZATION, validator.getDefaultMethod(ChargeTime.INSTALLMENT));

        // Default method for other charge times should be SEPARATE_PAYMENT (only one in
        // the set)
        assertEquals(FeeApplicationMethod.SEPARATE_PAYMENT, validator.getDefaultMethod(ChargeTime.SPECIFIED_DUE_DATE));
        assertEquals(FeeApplicationMethod.SEPARATE_PAYMENT, validator.getDefaultMethod(ChargeTime.OVERDUE_INSTALLMENT));
        assertEquals(FeeApplicationMethod.SEPARATE_PAYMENT, validator.getDefaultMethod(ChargeTime.OVERDUE_MATURITY));
    }

    @Test
    public void testGetAllowedMethodsForInvalidChargeTime() {
        // Should return empty set for null or invalid charge time
        assertTrue(validator.getAllowedMethods(null).isEmpty());
    }

    @Test
    public void testGetDefaultMethodForInvalidChargeTime() {
        // Should return SEPARATE_PAYMENT for null or invalid charge time
        assertEquals(FeeApplicationMethod.SEPARATE_PAYMENT, validator.getDefaultMethod(null));
    }
}
