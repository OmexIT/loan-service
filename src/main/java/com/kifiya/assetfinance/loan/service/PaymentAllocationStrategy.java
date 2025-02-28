package com.kifiya.assetfinance.loan.service;

import java.math.BigDecimal;

import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.Repayment;

/**
 * Strategy interface for allocating payments to different components
 * (principal, interest, fees, penalties) based on product rules.
 */
public interface PaymentAllocationStrategy {

	/**
	 * Allocates a payment amount to different components
	 * 
	 * @param loan
	 *            The loan
	 * @param repayment
	 *            The repayment installment (may be null for overpayments)
	 * @param paymentAmount
	 *            The total payment amount
	 * @return The allocation result
	 */
	TransactionAllocation allocatePayment(Loan loan, Repayment repayment, BigDecimal paymentAmount);

	/**
	 * Determines if this strategy applies to the given loan
	 * 
	 * @param loan
	 *            The loan
	 * @return true if this strategy applies to the loan
	 */
	boolean appliesTo(Loan loan);

	/**
	 * Gets the strategy name
	 * 
	 * @return The strategy name
	 */
	String getStrategyName();

	/**
	 * Class representing the allocation of a payment to different components
	 */
	class TransactionAllocation {
		private BigDecimal principalPortion;
		private BigDecimal interestPortion;
		private BigDecimal feePortion;
		private BigDecimal penaltyPortion;
		private BigDecimal totalAllocated;

		public TransactionAllocation() {
			this.principalPortion = BigDecimal.ZERO;
			this.interestPortion = BigDecimal.ZERO;
			this.feePortion = BigDecimal.ZERO;
			this.penaltyPortion = BigDecimal.ZERO;
			this.totalAllocated = BigDecimal.ZERO;
		}

		public BigDecimal getPrincipalPortion() {
			return principalPortion;
		}

		public void setPrincipalPortion(BigDecimal principalPortion) {
			this.principalPortion = principalPortion;
			updateTotal();
		}

		public BigDecimal getInterestPortion() {
			return interestPortion;
		}

		public void setInterestPortion(BigDecimal interestPortion) {
			this.interestPortion = interestPortion;
			updateTotal();
		}

		public BigDecimal getFeePortion() {
			return feePortion;
		}

		public void setFeePortion(BigDecimal feePortion) {
			this.feePortion = feePortion;
			updateTotal();
		}

		public BigDecimal getPenaltyPortion() {
			return penaltyPortion;
		}

		public void setPenaltyPortion(BigDecimal penaltyPortion) {
			this.penaltyPortion = penaltyPortion;
			updateTotal();
		}

		public BigDecimal getTotalAllocated() {
			return totalAllocated;
		}

		private void updateTotal() {
			this.totalAllocated = principalPortion.add(interestPortion).add(feePortion).add(penaltyPortion);
		}

		/**
		 * Validates that the allocation is valid
		 * 
		 * @param paymentAmount
		 *            The total payment amount
		 * @return true if valid, false otherwise
		 */
		public boolean isValid(BigDecimal paymentAmount) {
			return totalAllocated.compareTo(paymentAmount) == 0;
		}
	}
}
