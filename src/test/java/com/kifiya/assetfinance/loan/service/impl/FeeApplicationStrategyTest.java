package com.kifiya.assetfinance.loan.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kifiya.assetfinance.loan.enums.ChargeCalculationMethod;
import com.kifiya.assetfinance.loan.enums.ChargeTime;
import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanCharge;
import com.kifiya.assetfinance.loan.model.LoanTransaction;
import com.kifiya.assetfinance.loan.model.Repayment;
import com.kifiya.assetfinance.loan.service.FeeApplicationStrategy;
import com.kifiya.assetfinance.loan.service.RepaymentScheduleGenerator;

@ExtendWith(MockitoExtension.class)
public class FeeApplicationStrategyTest {

    @Mock
    private RepaymentScheduleGenerator repaymentScheduleGenerator;

    private Loan loan;
    private LoanCharge charge;
    private FeeApplicationStrategy upfrontDeductionStrategy;
    private FeeApplicationStrategy capitalizationStrategy;
    private FeeApplicationStrategy separatePaymentStrategy;
    private FeeApplicationStrategy amortizationStrategy;

    @BeforeEach
    public void setUp() {
        // Create strategies
        upfrontDeductionStrategy = new UpfrontDeductionStrategy();
        capitalizationStrategy = new CapitalizationStrategy(repaymentScheduleGenerator);
        separatePaymentStrategy = new SeparatePaymentStrategy();
        amortizationStrategy = new AmortizationStrategy();

        // Create loan
        loan = Loan.builder()
                .id(UUID.randomUUID())
                .customerId(UUID.randomUUID())
                .productId(UUID.randomUUID())
                .accountNumber("LOAN-123")
                .principal(BigDecimal.valueOf(10000))
                .interestRate(BigDecimal.valueOf(0.15))
                .termInDays(365)
                .disbursementDate(LocalDate.now())
                .maturityDate(LocalDate.now().plusDays(365))
                .status(LoanStatus.APPROVED)
                .outstandingPrincipal(BigDecimal.valueOf(10000))
                .outstandingInterest(BigDecimal.ZERO)
                .outstandingFees(BigDecimal.ZERO)
                .outstandingPenalties(BigDecimal.ZERO)
                .totalOutstanding(BigDecimal.valueOf(10000))
                .completedInstallments(0)
                .remainingInstallments(12)
                .charges(new HashSet<>())
                .repaymentSchedule(new HashSet<>())
                .transactions(new HashSet<>())
                .build();

        // Create charge
        charge = LoanCharge.builder()
                .id(UUID.randomUUID())
                .loanId(loan.getId())
                .name("Processing Fee")
                .chargeTime(ChargeTime.DISBURSEMENT)
                .calculationMethod(ChargeCalculationMethod.FLAT)
                .amount(BigDecimal.valueOf(500))
                .paid(false)
                .waived(false)
                .build();
    }

    @Test
    public void testUpfrontDeductionStrategy() {
        // Set fee application method
        charge.setFeeApplicationMethod(FeeApplicationMethod.UPFRONT_DEDUCTION);

        // Apply fee
        upfrontDeductionStrategy.applyFee(loan, charge);

        // Verify charge is marked as paid
        assertTrue(charge.isPaid());

        // Verify transaction was created
        assertEquals(1, loan.getTransactions().size());

        // Verify loan balances were updated
        assertEquals(BigDecimal.valueOf(500), loan.getOutstandingFees());
        assertEquals(BigDecimal.valueOf(10500), loan.getTotalOutstanding());

        // Verify no changes to repayment schedule
        upfrontDeductionStrategy.adjustRepaymentSchedule(loan, charge);
        assertEquals(0, loan.getRepaymentSchedule().size());
    }

    @Test
    public void testCapitalizationStrategy() {
        // Set fee application method
        charge.setFeeApplicationMethod(FeeApplicationMethod.CAPITALIZATION);

        // Create mock repayment schedule
        Set<Repayment> mockSchedule = new HashSet<>();
        when(repaymentScheduleGenerator.generateSchedule(loan)).thenReturn(mockSchedule);

        // Apply fee
        capitalizationStrategy.applyFee(loan, charge);

        // Verify charge is marked as paid
        assertTrue(charge.isPaid());

        // Verify transaction was created
        assertEquals(1, loan.getTransactions().size());

        // Verify loan balances were updated
        assertEquals(BigDecimal.valueOf(10500), loan.getPrincipal());
        assertEquals(BigDecimal.valueOf(10500), loan.getOutstandingPrincipal());
        assertEquals(BigDecimal.valueOf(10500), loan.getTotalOutstanding());

        // Verify repayment schedule was regenerated
        capitalizationStrategy.adjustRepaymentSchedule(loan, charge);
        assertEquals(mockSchedule, loan.getRepaymentSchedule());
        assertEquals(0, loan.getCompletedInstallments());
        assertEquals(mockSchedule.size(), loan.getRemainingInstallments());
    }

    @Test
    public void testSeparatePaymentStrategy() {
        // Set fee application method
        charge.setFeeApplicationMethod(FeeApplicationMethod.SEPARATE_PAYMENT);

        // Apply fee
        separatePaymentStrategy.applyFee(loan, charge);

        // Verify charge is marked as paid
        assertTrue(charge.isPaid());

        // Verify transaction was created
        assertEquals(1, loan.getTransactions().size());

        // Verify loan balances were updated
        assertEquals(BigDecimal.valueOf(500), loan.getOutstandingFees());
        assertEquals(BigDecimal.valueOf(10500), loan.getTotalOutstanding());

        // Verify no changes to repayment schedule
        separatePaymentStrategy.adjustRepaymentSchedule(loan, charge);
        assertEquals(0, loan.getRepaymentSchedule().size());
    }

    @Test
    public void testAmortizationStrategy() {
        // Set fee application method
        charge.setFeeApplicationMethod(FeeApplicationMethod.AMORTIZATION);

        // Create repayment schedule with 3 installments
        Set<Repayment> repayments = new HashSet<>();
        for (int i = 1; i <= 3; i++) {
            repayments.add(Repayment.builder()
                    .id(UUID.randomUUID())
                    .loanId(loan.getId())
                    .installmentNumber(i)
                    .dueDate(LocalDate.now().plusMonths(i))
                    .principalAmount(BigDecimal.valueOf(3000))
                    .interestAmount(BigDecimal.valueOf(100))
                    .feeAmount(BigDecimal.ZERO)
                    .penaltyAmount(BigDecimal.ZERO)
                    .totalAmount(BigDecimal.valueOf(3100))
                    .paidAmount(BigDecimal.ZERO)
                    .outstandingAmount(BigDecimal.valueOf(3100))
                    .build());
        }
        loan.setRepaymentSchedule(repayments);

        // Apply fee
        amortizationStrategy.applyFee(loan, charge);

        // Verify charge is marked as paid
        assertTrue(charge.isPaid());

        // Verify transaction was created
        assertEquals(1, loan.getTransactions().size());

        // Verify loan balances were updated
        assertEquals(BigDecimal.valueOf(500), loan.getOutstandingFees());
        assertEquals(BigDecimal.valueOf(10500), loan.getTotalOutstanding());

        // Verify repayment schedule was adjusted
        amortizationStrategy.adjustRepaymentSchedule(loan, charge);

        // Each installment should have fee amount of 166.67 (500/3 = 166.67)
        // Last installment should have the remainder to account for rounding
        BigDecimal totalFeeAmount = BigDecimal.ZERO;
        for (Repayment repayment : loan.getRepaymentSchedule()) {
            totalFeeAmount = totalFeeAmount.add(repayment.getFeeAmount());
            assertTrue(repayment.getFeeAmount().compareTo(BigDecimal.ZERO) > 0);
            assertEquals(
                    repayment.getPrincipalAmount().add(repayment.getInterestAmount()).add(repayment.getFeeAmount()),
                    repayment.getTotalAmount());
            assertEquals(repayment.getTotalAmount(), repayment.getOutstandingAmount());
        }

        // Total fee amount should equal the charge amount
        assertEquals(0, charge.getAmount().compareTo(totalFeeAmount));
    }

    @Test
    public void testAppliesTo() {
        assertTrue(upfrontDeductionStrategy.appliesTo(FeeApplicationMethod.UPFRONT_DEDUCTION));
        assertFalse(upfrontDeductionStrategy.appliesTo(FeeApplicationMethod.CAPITALIZATION));

        assertTrue(capitalizationStrategy.appliesTo(FeeApplicationMethod.CAPITALIZATION));
        assertFalse(capitalizationStrategy.appliesTo(FeeApplicationMethod.SEPARATE_PAYMENT));

        assertTrue(separatePaymentStrategy.appliesTo(FeeApplicationMethod.SEPARATE_PAYMENT));
        assertFalse(separatePaymentStrategy.appliesTo(FeeApplicationMethod.AMORTIZATION));

        assertTrue(amortizationStrategy.appliesTo(FeeApplicationMethod.AMORTIZATION));
        assertFalse(amortizationStrategy.appliesTo(FeeApplicationMethod.UPFRONT_DEDUCTION));
    }
}
