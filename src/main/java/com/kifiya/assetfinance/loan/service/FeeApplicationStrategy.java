package com.kifiya.assetfinance.loan.service;

import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanCharge;

/**
 * Strategy interface for applying fees to loans using different methods
 */
public interface FeeApplicationStrategy {

	/**
	 * Applies a fee to a loan according to the strategy
	 * 
	 * @param loan
	 *            The loan to apply the fee to
	 * @param charge
	 *            The charge representing the fee
	 */
	void applyFee(Loan loan, LoanCharge charge);

	/**
	 * Adjusts the repayment schedule based on the fee application method
	 * 
	 * @param loan
	 *            The loan whose repayment schedule needs adjustment
	 * @param charge
	 *            The charge that was applied
	 */
	void adjustRepaymentSchedule(Loan loan, LoanCharge charge);

	/**
	 * Determines if this strategy applies to the given fee application method
	 * 
	 * @param method
	 *            The fee application method
	 * @return true if this strategy applies to the method, false otherwise
	 */
	boolean appliesTo(FeeApplicationMethod method);
}
