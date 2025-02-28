package com.kifiya.assetfinance.loan.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.Repayment;

/**
 * Interface for repayment schedule generators
 */
public interface RepaymentScheduleGenerator {
	/**
	 * Generates a repayment schedule for a loan
	 *
	 * @param loan
	 *            The loan to generate the schedule for
	 * @return A set of repayment installments
	 */
	Set<Repayment> generateSchedule(Loan loan);

	/**
	 * Generates a repayment schedule for a loan with custom parameters
	 *
	 * @param loan
	 *            The loan to generate the schedule for
	 * @param startDate
	 *            The start date for the schedule
	 * @param termInDays
	 *            The term in days
	 * @param principal
	 *            The principal amount
	 * @param interest
	 *            The interest amount
	 * @return A set of repayment installments
	 */
	Set<Repayment> generateSchedule(Loan loan, LocalDate startDate, Integer termInDays, BigDecimal principal,
			BigDecimal interest);

	/**
	 * Generates a repayment schedule for the remaining installments of a loan
	 *
	 * @param loan
	 *            The loan to generate the schedule for
	 * @param startDate
	 *            The start date for the schedule
	 * @param remainingInstallments
	 *            The number of remaining installments
	 * @param outstandingPrincipal
	 *            The outstanding principal amount
	 * @param outstandingInterest
	 *            The outstanding interest amount
	 * @return A set of repayment installments
	 */
	Set<Repayment> generateRemainingSchedule(Loan loan, LocalDate startDate, int remainingInstallments,
			BigDecimal outstandingPrincipal, BigDecimal outstandingInterest);

	/**
	 * Checks if this generator applies to a loan
	 *
	 * @param loan
	 *            The loan to check
	 * @return True if this generator applies to the loan
	 */
	boolean appliesTo(Loan loan);
}
