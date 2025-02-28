package com.kifiya.assetfinance.loan.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.kifiya.assetfinance.loan.model.InterestCalculationRecord;

/**
 * Strategy interface for different interest calculation methods
 */
public interface InterestCalculationStrategy {

	/**
	 * Calculate interest for a loan
	 * 
	 * @param loanId
	 *            The loan ID
	 * @param principal
	 *            The principal amount
	 * @param interestRate
	 *            The interest rate
	 * @param fromDate
	 *            The from date
	 * @param toDate
	 *            The to date
	 * @param calculationDate
	 *            The calculation date
	 * @return The interest calculation record
	 */
	InterestCalculationRecord calculateInterest(UUID loanId, BigDecimal principal, BigDecimal interestRate,
			LocalDate fromDate, LocalDate toDate, LocalDate calculationDate);

	/**
	 * Get the name of the calculation method
	 * 
	 * @return The calculation method name
	 */
	String getCalculationMethod();

	/**
	 * Preview interest calculation without creating a record
	 * 
	 * @param principal
	 *            The principal amount
	 * @param interestRate
	 *            The interest rate
	 * @param fromDate
	 *            The from date
	 * @param toDate
	 *            The to date
	 * @return The calculated interest amount
	 */
	BigDecimal previewInterestAmount(BigDecimal principal, BigDecimal interestRate, LocalDate fromDate,
			LocalDate toDate);
}
