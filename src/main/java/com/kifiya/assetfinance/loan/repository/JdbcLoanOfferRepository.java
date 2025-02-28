package com.kifiya.assetfinance.loan.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.kifiya.assetfinance.loan.model.LoanOffer;

/**
 * JDBC repository for loan offers This is used for persisting selected offers
 * to the database
 */
@Repository
public interface JdbcLoanOfferRepository extends CrudRepository<LoanOffer, UUID> {

	/**
	 * Find offers by customer ID and status
	 * 
	 * @param customerId
	 *            The customer ID
	 * @param status
	 *            The offer status
	 * @return A list of matching offers
	 */
	@Query("SELECT * FROM loan_offers WHERE customer_id = :customerId AND status = :status")
	List<LoanOffer> findByCustomerIdAndStatus(@Param("customerId") UUID customerId, @Param("status") String status);

	/**
	 * Find an offer by ID and customer ID
	 * 
	 * @param id
	 *            The offer ID
	 * @param customerId
	 *            The customer ID
	 * @return The offer if found
	 */
	@Query("SELECT * FROM loan_offers WHERE id = :id AND customer_id = :customerId")
	Optional<LoanOffer> findByIdAndCustomerId(@Param("id") UUID id, @Param("customerId") UUID customerId);

	/**
	 * Find offers by loan ID
	 * 
	 * @param loanId
	 *            The loan ID
	 * @return A list of matching offers
	 */
	@Query("SELECT * FROM loan_offers WHERE loan_id = :loanId")
	List<LoanOffer> findByLoanId(@Param("loanId") UUID loanId);
}
