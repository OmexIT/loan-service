package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.Repayment;
import com.kifiya.assetfinance.loan.service.PaymentAllocationStrategy;

/**
 * Default implementation of payment allocation strategy. Allocates payments in
 * the following order: fees → penalties → interest → principal
 */
@Component
public class DefaultPaymentAllocationStrategy implements PaymentAllocationStrategy {

	private static final String STRATEGY_NAME = "DEFAULT";

	@Override
	public TransactionAllocation allocatePayment(Loan loan, Repayment repayment, BigDecimal paymentAmount) {
		if (paymentAmount == null || paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new IllegalArgumentException("Payment amount must be positive");
		}

		TransactionAllocation allocation = new TransactionAllocation();
		BigDecimal remainingAmount = paymentAmount;

		// If no specific repayment is provided, allocate based on loan outstanding
		// balances
		if (repayment == null) {
			// 1. Allocate to fees
			BigDecimal outstandingFees = loan.getOutstandingFees() != null
					? loan.getOutstandingFees()
					: BigDecimal.ZERO;
			BigDecimal feePortion = outstandingFees.min(remainingAmount);
			allocation.setFeePortion(feePortion);
			remainingAmount = remainingAmount.subtract(feePortion);

			// 2. Allocate to penalties
			if (remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
				BigDecimal outstandingPenalties = loan.getOutstandingPenalties() != null
						? loan.getOutstandingPenalties()
						: BigDecimal.ZERO;
				BigDecimal penaltyPortion = outstandingPenalties.min(remainingAmount);
				allocation.setPenaltyPortion(penaltyPortion);
				remainingAmount = remainingAmount.subtract(penaltyPortion);
			}

			// 3. Allocate to interest
			if (remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
				BigDecimal outstandingInterest = loan.getOutstandingInterest() != null
						? loan.getOutstandingInterest()
						: BigDecimal.ZERO;
				BigDecimal interestPortion = outstandingInterest.min(remainingAmount);
				allocation.setInterestPortion(interestPortion);
				remainingAmount = remainingAmount.subtract(interestPortion);
			}

			// 4. Allocate to principal
			if (remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
				BigDecimal outstandingPrincipal = loan.getOutstandingPrincipal() != null
						? loan.getOutstandingPrincipal()
						: BigDecimal.ZERO;
				BigDecimal principalPortion = outstandingPrincipal.min(remainingAmount);
				allocation.setPrincipalPortion(principalPortion);
				remainingAmount = remainingAmount.subtract(principalPortion);
			}
		} else {
			// Allocate based on specific repayment installment

			// 1. Allocate to fees
			BigDecimal outstandingFees = repayment.getFeeAmount()
					.subtract(repayment.getFeesPaid() != null ? repayment.getFeesPaid() : BigDecimal.ZERO);
			BigDecimal feePortion = outstandingFees.min(remainingAmount);
			allocation.setFeePortion(feePortion);
			remainingAmount = remainingAmount.subtract(feePortion);

			// 2. Allocate to penalties
			if (remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
				BigDecimal outstandingPenalties = repayment.getPenaltyAmount().subtract(
						repayment.getPenaltiesPaid() != null ? repayment.getPenaltiesPaid() : BigDecimal.ZERO);
				BigDecimal penaltyPortion = outstandingPenalties.min(remainingAmount);
				allocation.setPenaltyPortion(penaltyPortion);
				remainingAmount = remainingAmount.subtract(penaltyPortion);
			}

			// 3. Allocate to interest
			if (remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
				BigDecimal outstandingInterest = repayment.getInterestAmount()
						.subtract(repayment.getInterestPaid() != null ? repayment.getInterestPaid() : BigDecimal.ZERO);
				BigDecimal interestPortion = outstandingInterest.min(remainingAmount);
				allocation.setInterestPortion(interestPortion);
				remainingAmount = remainingAmount.subtract(interestPortion);
			}

			// 4. Allocate to principal
			if (remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
				BigDecimal outstandingPrincipal = repayment.getPrincipalAmount().subtract(
						repayment.getPrincipalPaid() != null ? repayment.getPrincipalPaid() : BigDecimal.ZERO);
				BigDecimal principalPortion = outstandingPrincipal.min(remainingAmount);
				allocation.setPrincipalPortion(principalPortion);
				remainingAmount = remainingAmount.subtract(principalPortion);
			}
		}

		// Handle any remaining amount (overpayment)
		if (remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
			// Allocate overpayment to principal by default
			BigDecimal currentPrincipal = allocation.getPrincipalPortion();
			allocation.setPrincipalPortion(currentPrincipal.add(remainingAmount));
		}

		// Ensure all amounts are properly rounded
		allocation.setPrincipalPortion(allocation.getPrincipalPortion().setScale(2, RoundingMode.HALF_UP));
		allocation.setInterestPortion(allocation.getInterestPortion().setScale(2, RoundingMode.HALF_UP));
		allocation.setFeePortion(allocation.getFeePortion().setScale(2, RoundingMode.HALF_UP));
		allocation.setPenaltyPortion(allocation.getPenaltyPortion().setScale(2, RoundingMode.HALF_UP));

		return allocation;
	}

	@Override
	public boolean appliesTo(Loan loan) {
		// This is the default strategy, so it applies if no specific strategy is
		// defined
		return loan.getPaymentAllocationStrategy() == null
				|| STRATEGY_NAME.equalsIgnoreCase(loan.getPaymentAllocationStrategy());
	}

	@Override
	public String getStrategyName() {
		return STRATEGY_NAME;
	}
}
