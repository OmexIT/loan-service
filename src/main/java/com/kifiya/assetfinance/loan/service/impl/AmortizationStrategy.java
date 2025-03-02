package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.enums.TransactionType;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanCharge;
import com.kifiya.assetfinance.loan.model.LoanTransaction;
import com.kifiya.assetfinance.loan.model.Repayment;
import com.kifiya.assetfinance.loan.service.FeeApplicationStrategy;

/**
 * Strategy for applying fees by spreading them across the repayment schedule
 */
@Component
public class AmortizationStrategy implements FeeApplicationStrategy {

    @Override
    public void applyFee(Loan loan, LoanCharge charge) {
        // Mark charge as paid
        charge.setPaid(true);

        // Create transaction for the charge
        LoanTransaction chargeTransaction = LoanTransaction.builder()
                .id(UUID.randomUUID())
                .loanId(loan.getId())
                .type(TransactionType.CHARGE_APPLIED)
                .transactionDate(Instant.now())
                .amount(charge.getAmount())
                .feePortion(charge.getAmount())
                .outstandingPrincipal(loan.getOutstandingPrincipal())
                .outstandingInterest(loan.getOutstandingInterest())
                .outstandingFees(loan.getOutstandingFees() != null ? loan.getOutstandingFees().add(charge.getAmount())
                        : charge.getAmount())
                .outstandingPenalties(loan.getOutstandingPenalties())
                .notes("Applied amortized charge: " + charge.getName())
                .build();

        chargeTransaction.initialize();
        loan.addTransaction(chargeTransaction);

        // Update loan's outstanding fees
        loan.setOutstandingFees(loan.getOutstandingFees() != null ? loan.getOutstandingFees().add(charge.getAmount())
                : charge.getAmount());
        loan.setTotalOutstanding(loan.getTotalOutstanding().add(charge.getAmount()));
    }

    @Override
    public void adjustRepaymentSchedule(Loan loan, LoanCharge charge) {
        // Distribute fee amount across all installments
        int installmentCount = loan.getRepaymentSchedule().size();

        if (installmentCount == 0) {
            return;
        }

        // Calculate fee per installment
        BigDecimal feePerInstallment = charge.getAmount()
                .divide(BigDecimal.valueOf(installmentCount), 2, RoundingMode.HALF_UP);

        // Keep track of total fee allocated to handle rounding issues
        BigDecimal totalFeeAllocated = BigDecimal.ZERO;

        // Distribute fee across installments
        for (Repayment repayment : loan.getRepaymentSchedule()) {
            // For the last installment, adjust to ensure the total matches the charge
            // amount
            if (repayment.getInstallmentNumber() == installmentCount) {
                BigDecimal remainingFee = charge.getAmount().subtract(totalFeeAllocated);
                repayment.setFeeAmount(repayment.getFeeAmount().add(remainingFee));
                repayment.setTotalAmount(repayment.getTotalAmount().add(remainingFee));
                repayment.setOutstandingAmount(repayment.getOutstandingAmount().add(remainingFee));
            } else {
                repayment.setFeeAmount(repayment.getFeeAmount().add(feePerInstallment));
                repayment.setTotalAmount(repayment.getTotalAmount().add(feePerInstallment));
                repayment.setOutstandingAmount(repayment.getOutstandingAmount().add(feePerInstallment));
                totalFeeAllocated = totalFeeAllocated.add(feePerInstallment);
            }
        }
    }

    @Override
    public boolean appliesTo(FeeApplicationMethod method) {
        return FeeApplicationMethod.AMORTIZATION == method;
    }
}
