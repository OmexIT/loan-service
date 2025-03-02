package com.kifiya.assetfinance.loan.service.impl;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.enums.TransactionType;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanCharge;
import com.kifiya.assetfinance.loan.model.LoanTransaction;
import com.kifiya.assetfinance.loan.model.Repayment;
import com.kifiya.assetfinance.loan.service.FeeApplicationStrategy;
import com.kifiya.assetfinance.loan.service.RepaymentScheduleGenerator;

/**
 * Strategy for applying fees by adding them to the principal amount
 * (capitalization)
 */
@Component
public class CapitalizationStrategy implements FeeApplicationStrategy {

    private final RepaymentScheduleGenerator repaymentScheduleGenerator;

    @Autowired
    public CapitalizationStrategy(RepaymentScheduleGenerator equalInstallmentsScheduleGenerator) {
        this.repaymentScheduleGenerator = equalInstallmentsScheduleGenerator;
    }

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
                .principalPortion(charge.getAmount()) // This increases principal
                .outstandingPrincipal(loan.getOutstandingPrincipal().add(charge.getAmount()))
                .outstandingInterest(loan.getOutstandingInterest())
                .outstandingFees(loan.getOutstandingFees())
                .outstandingPenalties(loan.getOutstandingPenalties())
                .notes("Capitalized charge: " + charge.getName())
                .build();

        chargeTransaction.initialize();
        loan.addTransaction(chargeTransaction);

        // Increase loan principal
        loan.setPrincipal(loan.getPrincipal().add(charge.getAmount()));
        loan.setOutstandingPrincipal(loan.getOutstandingPrincipal().add(charge.getAmount()));
        loan.setTotalOutstanding(loan.getTotalOutstanding().add(charge.getAmount()));
    }

    @Override
    public void adjustRepaymentSchedule(Loan loan, LoanCharge charge) {
        // Regenerate repayment schedule with increased principal
        Set<Repayment> newSchedule = repaymentScheduleGenerator.generateSchedule(loan);
        loan.setRepaymentSchedule(newSchedule);

        // Update installment counts
        loan.setCompletedInstallments(0);
        loan.setRemainingInstallments(newSchedule.size());
    }

    @Override
    public boolean appliesTo(FeeApplicationMethod method) {
        return FeeApplicationMethod.CAPITALIZATION == method;
    }
}
