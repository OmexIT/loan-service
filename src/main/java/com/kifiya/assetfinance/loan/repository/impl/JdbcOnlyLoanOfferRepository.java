package com.kifiya.assetfinance.loan.repository.impl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import com.kifiya.assetfinance.loan.enums.OfferStatus;
import com.kifiya.assetfinance.loan.model.LoanOffer;
import com.kifiya.assetfinance.loan.repository.JdbcLoanOfferRepository;
import com.kifiya.assetfinance.loan.repository.LoanOfferRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * JDBC-only implementation of the LoanOfferRepository Used when Redis is
 * disabled
 */
@Slf4j
@Repository
@Primary
@RequiredArgsConstructor
@ConditionalOnProperty(name = "spring.data.redis.enabled", havingValue = "false")
public class JdbcOnlyLoanOfferRepository implements LoanOfferRepository {

	private final JdbcLoanOfferRepository jdbcRepository;

	@Override
	public void save(LoanOffer offer) {
		log.debug("Saving loan offer to database: {}", offer.getId());
		jdbcRepository.save(offer);
	}

	@Override
	public Optional<LoanOffer> findById(UUID id) {
		log.debug("Finding loan offer by ID from database: {}", id);
		return jdbcRepository.findById(id);
	}

	@Override
	public Optional<LoanOffer> findByIdAndCustomerId(UUID id, UUID customerId) {
		log.debug("Finding loan offer by ID and customer ID from database: {}, {}", id, customerId);
		return jdbcRepository.findByIdAndCustomerId(id, customerId);
	}

	@Override
	public List<LoanOffer> findByCustomerIdAndStatus(UUID customerId, OfferStatus status) {
		log.debug("Finding loan offers by customer ID and status from database: {}, {}", customerId, status);
		return jdbcRepository.findByCustomerIdAndStatus(customerId, status.name());
	}

	@Override
	public void deleteById(UUID id) {
		log.debug("Deleting loan offer from database: {}", id);
		jdbcRepository.deleteById(id);
	}
}
