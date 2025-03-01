package com.kifiya.assetfinance.loan.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.kifiya.assetfinance.loan.enums.TransactionType;
import com.kifiya.assetfinance.loan.model.Loan;

/**
 * Repository interface for the Loan aggregate root. In Spring Data JDBC, we
 * only need a repository for the aggregate root. Child entities (Repayment,
 * LoanCharge, LoanTransaction) are managed through the aggregate root.
 */
@Repository
public interface LoanRepository extends CrudRepository<Loan, UUID> {

	/**
	 * Finds all loans for a specific customer
	 */
	List<Loan> findByCustomerId(UUID customerId);

	/**
	 * Finds all loans with a specific status
	 */
	@Query("SELECT * FROM loans WHERE status = :status")
	List<Loan> findByStatus(@Param("status") String status);

	/**
	 * Finds all active loans with payments due before a certain date
	 */
	@Query("SELECT * FROM loans l WHERE l.status = :status AND l.next_payment_due_date < :date")
	List<Loan> findByStatusAndNextPaymentDueDateBefore(@Param("status") String status, @Param("date") LocalDate date);

	/**
	 * Finds all loans for a specific product
	 */
	List<Loan> findByProductId(UUID productId);

	/**
	 * Find loans with transactions in a date range
	 */
	@Query("""
			SELECT l.* FROM loans l
			WHERE l.id = :loanId
			AND EXISTS (
			    SELECT 1 FROM loan_transactions t
			    WHERE t.loan_id = l.id
			    AND t.transaction_date BETWEEN :startDate AND :endDate
			)
			""")
	Optional<Loan> findByIdAndTransactionDateBetween(@Param("loanId") UUID loanId,
			@Param("startDate") Instant startDate, @Param("endDate") Instant endDate);

	/**
	 * Find loans with transactions of specific types
	 */
	@Query("""
			SELECT DISTINCT l.* FROM loans l
			JOIN loan_transactions t ON t.loan_id = l.id
			WHERE t.type IN (:types)
			""")
	List<Loan> findByTransactionTypes(@Param("types") List<TransactionType> types);

	/**
	 * Find loans with non-reversed transactions
	 */
	@Query("""
			SELECT DISTINCT l.* FROM loans l
			JOIN loan_transactions t ON t.loan_id = l.id
			WHERE t.reversed = false
			""")
	List<Loan> findByNonReversedTransactions();

	/**
	 * Find loans with transactions affecting a specific repayment
	 */
	@Query("""
			SELECT DISTINCT l.* FROM loans l
			JOIN loan_transactions t ON t.loan_id = l.id
			JOIN loan_transaction_affected_repayments ar ON ar.transaction_id = t.id
			WHERE ar.repayment_id = :repaymentId
			""")
	List<Loan> findByAffectedRepaymentId(@Param("repaymentId") UUID repaymentId);

	/**
	 * Find loans with repayments due before a date and having a specific status
	 */
	@Query("""
			SELECT DISTINCT l.* FROM loans l
			JOIN repayments r ON r.loan_id = l.id
			WHERE r.due_date < :date AND r.status = :status
			""")
	List<Loan> findByRepaymentDueDateBeforeAndStatus(@Param("date") LocalDate date, @Param("status") String status);

	/**
	 * Find loans with maturity date before a specific date and having a specific
	 * status
	 */
	@Query("SELECT * FROM loans WHERE maturity_date < :date AND status = :status")
	List<Loan> findByMaturityDateBeforeAndStatus(@Param("date") LocalDate date, @Param("status") String status);

	/**
	 * Find a loan's latest transaction
	 */
	@Query("""
			SELECT l.* FROM loans l
			JOIN loan_transactions t ON t.loan_id = l.id
			WHERE l.id = :loanId
			ORDER BY t.transaction_date DESC
			LIMIT 1
			""")
	Optional<Loan> findWithLatestTransaction(@Param("loanId") UUID loanId);

}
