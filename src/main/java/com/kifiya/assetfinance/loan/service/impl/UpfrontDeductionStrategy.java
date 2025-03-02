package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.enums.TransactionType;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanCharge;
import com.kifiya.assetfinance.loan.model.LoanTransaction;
import com.kifiya.assetfinance.loan.service.FeeApplicationStrategy;

/**
 * Strategy for applying fees as an upfront deduction from the disbursement
 * amount
 */
@Component
public class UpfrontDeductionStrategy implements FeeApplicationStrategy {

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
                .notes("Applied upfront deduction charge: " + charge.getName())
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
        // No adjustment needed for upfront deduction
        // The repayment schedule is based on the principal amount,
        // which is not affected by this fee application method
    }

    @Override
    public boolean appliesTo(FeeApplicationMethod method) {
        return FeeApplicationMethod.UPFRONT_DEDUCTION == method;
    }
}
