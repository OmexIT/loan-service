package com.kifiya.assetfinance.loan.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.kifiya.assetfinance.loan.model.InterestCalculationRecord;

/**
 * Repository for interest calculation records
 */
@Repository
public interface InterestCalculationRecordRepository extends CrudRepository<InterestCalculationRecord, UUID> {

	/**
	 * Find all interest calculation records for a loan
	 * 
	 * @param loanId
	 *            The loan ID
	 * @return The interest calculation records
	 */
	List<InterestCalculationRecord> findByLoanId(UUID loanId);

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
	List<InterestCalculationRecord> findByLoanIdAndCalculationDateBetween(UUID loanId, LocalDate fromDate,
			LocalDate toDate);

	/**
	 * Find the latest interest calculation record for a loan
	 * 
	 * @param loanId
	 *            The loan ID
	 * @return The latest interest calculation record
	 */
	@Query("SELECT * FROM interest_calculation_records WHERE loan_id = :loanId ORDER BY calculation_date DESC LIMIT 1")
	Optional<InterestCalculationRecord> findLatestByLoanId(@Param("loanId") UUID loanId);

	/**
	 * Find all interest calculation records that have not been posted
	 * 
	 * @return The interest calculation records
	 */
	List<InterestCalculationRecord> findByPostedFalse();

	/**
	 * Find all interest calculation records for a loan that have not been posted
	 * 
	 * @param loanId
	 *            The loan ID
	 * @return The interest calculation records
	 */
	List<InterestCalculationRecord> findByLoanIdAndPostedFalse(UUID loanId);

	/**
	 * Find interest calculation record by transaction ID
	 * 
	 * @param transactionId
	 *            The transaction ID
	 * @return The interest calculation record
	 */
	Optional<InterestCalculationRecord> findByTransactionId(UUID transactionId);
}
