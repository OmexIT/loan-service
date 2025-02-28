package com.kifiya.assetfinance.loan.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.kifiya.assetfinance.loan.model.InterestCalculationRecord;

/**
 * Service for calculating and managing interest on loans
 */
public interface InterestCalculationService {

	/**
	 * Calculate interest for a loan
	 * 
	 * @param loanId
	 *            The loan ID
	 * @param calculationDate
	 *            The calculation date
	 * @return The interest calculation record
	 */
	InterestCalculationRecord calculateInterest(UUID loanId, LocalDate calculationDate);

	/**
	 * Calculate interest for a loan for a specific period
	 * 
	 * @param loanId
	 *            The loan ID
	 * @param fromDate
	 *            The from date
	 * @param toDate
	 *            The to date
	 * @param calculationDate
	 *            The calculation date
	 * @return The interest calculation record
	 */
	InterestCalculationRecord calculateInterestForPeriod(UUID loanId, LocalDate fromDate, LocalDate toDate,
			LocalDate calculationDate);

	/**
	 * Preview interest calculation without creating a record
	 * 
	 * @param loanId
	 *            The loan ID
	 * @param calculationDate
	 *            The calculation date
	 * @return The calculated interest amount
	 */
	BigDecimal previewInterestAmount(UUID loanId, LocalDate calculationDate);

	/**
	 * Post interest calculation to create a transaction
	 * 
	 * @param calculationId
	 *            The calculation record ID
	 * @return The transaction ID
	 */
	UUID postInterestCalculation(UUID calculationId);

	/**
	 * Find all interest calculation records for a loan
	 * 
	 * @param loanId
	 *            The loan ID
	 * @return The interest calculation records
	 */
	List<InterestCalculationRecord> findCalculationRecordsForLoan(UUID loanId);

	/**
	 * Find all interest calculation records for a loan between dates
	 * 
	 * @param loanId
	 *            The loan ID
	 * @param fromDate
	 *            The from date
	 * @param toDate
	 *            The to date
	 * @return The interest calculation records
	 */
	List<InterestCalculationRecord> findCalculationRecordsForLoanBetweenDates(UUID loanId, LocalDate fromDate,
			LocalDate toDate);

	/**
	 * Find the latest interest calculation record for a loan
	 * 
	 * @param loanId
	 *            The loan ID
	 * @return The latest interest calculation record
	 */
	InterestCalculationRecord findLatestCalculationRecordForLoan(UUID loanId);

	/**
	 * Find all loans that need interest calculation
	 * 
	 * @param calculationDate
	 *            The calculation date
	 * @param frequency
	 *            The calculation frequency (DAILY, WEEKLY, MONTHLY)
	 * @return The loan IDs
	 */
	List<UUID> findLoansNeedingInterestCalculation(LocalDate calculationDate, String frequency);

	/**
	 * Process interest calculations for loans with the specified frequency
	 * 
	 * @param frequency
	 *            The calculation frequency (DAILY, WEEKLY, MONTHLY)
	 * @param calculationDate
	 *            The calculation date
	 * @return The number of loans processed
	 */
	int processInterestCalculations(String frequency, LocalDate calculationDate);
}
