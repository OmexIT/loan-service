package com.kifiya.assetfinance.loan.service;

import java.util.Set;

import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanTransaction;
import com.kifiya.assetfinance.loan.model.Repayment;

/**
 * Service for synchronizing payment schedules with transactions
 */
public interface ScheduleSynchronizationService {

	/**
	 * Synchronize the payment schedule with a transaction
	 * 
	 * @param loan
	 *            The loan
	 * @param transaction
	 *            The transaction
	 * @return The affected repayments
	 */
	Set<Repayment> synchronizeSchedule(Loan loan, LoanTransaction transaction);

	/**
	 * Restore the payment schedule after a transaction reversal
	 * 
	 * @param loan
	 *            The loan
	 * @param reversalTransaction
	 *            The reversal transaction
	 * @param originalTransaction
	 *            The original transaction being reversed
	 * @return The affected repayments
	 */
	Set<Repayment> restoreSchedule(Loan loan, LoanTransaction reversalTransaction, LoanTransaction originalTransaction);

	/**
	 * Determine the affected repayments for a payment
	 * 
	 * @param loan
	 *            The loan
	 * @param paymentAmount
	 *            The payment amount
	 * @return The affected repayments
	 */
	Set<Repayment> determineAffectedRepayments(Loan loan, LoanTransaction transaction);

	/**
	 * Update the payment status of repayments
	 * 
	 * @param loan
	 *            The loan
	 * @param repayments
	 *            The repayments to update
	 */
	void updateRepaymentStatus(Loan loan, Set<Repayment> repayments);

	/**
	 * Handle overpayments according to product rules
	 * 
	 * @param loan
	 *            The loan
	 * @param overpayment
	 *            The overpayment amount
	 * @param transaction
	 *            The transaction
	 * @return The affected repayments
	 */
	Set<Repayment> handleOverpayment(Loan loan, LoanTransaction transaction);

	/**
	 * Evaluate if the schedule needs to be recalculated
	 * 
	 * @param loan
	 *            The loan
	 * @return True if the schedule needs to be recalculated
	 */
	boolean evaluateScheduleRecalculation(Loan loan);
}
