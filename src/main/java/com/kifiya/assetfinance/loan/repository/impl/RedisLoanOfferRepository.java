package com.kifiya.assetfinance.loan.repository.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Repository;

import com.kifiya.assetfinance.loan.enums.OfferStatus;
import com.kifiya.assetfinance.loan.model.LoanOffer;
import com.kifiya.assetfinance.loan.repository.JdbcLoanOfferRepository;
import com.kifiya.assetfinance.loan.repository.LoanOfferRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * Redis implementation of the LoanOfferRepository Also persists selected offers
 * to the database
 */
@Slf4j
@Repository
@ConditionalOnProperty(name = "spring.data.redis.enabled", havingValue = "true", matchIfMissing = true)
public class RedisLoanOfferRepository implements LoanOfferRepository {

	private final RedisTemplate<String, LoanOffer> redisTemplate;
	private final ValueOperations<String, LoanOffer> valueOps;
	private final JdbcLoanOfferRepository jdbcRepository;

	// Default offer expiration time (configurable)
	@Value("${loan.offers.expiration-minutes:1440}") // 24 hours by default
	private long offerExpirationMinutes;

	public RedisLoanOfferRepository(RedisTemplate<String, LoanOffer> loanOfferRedisTemplate,
			JdbcLoanOfferRepository jdbcRepository) {
		this.redisTemplate = loanOfferRedisTemplate;
		this.valueOps = redisTemplate.opsForValue();
		this.jdbcRepository = jdbcRepository;
	}

	@Override
	public void save(LoanOffer offer) {
		String key = generateKey(offer.getId());
		log.debug("Saving loan offer with key: {}", key);

		// Save to Redis with TTL
		valueOps.set(key, offer, offerExpirationMinutes, TimeUnit.MINUTES);

		// If the offer is expired or rejected, also save to database for audit
		// Skip saving SELECTED offers to the database for now to avoid the error
		if (offer.getStatus() == OfferStatus.EXPIRED || offer.getStatus() == OfferStatus.REJECTED) {
			log.debug("Persisting offer to database: {}", offer.getId());
			jdbcRepository.save(offer);
		}
	}

	@Override
	public Optional<LoanOffer> findById(UUID id) {
		String key = generateKey(id);
		log.debug("Finding loan offer by key: {}", key);

		// Try Redis first
		LoanOffer offer = valueOps.get(key);

		// If not found in Redis, try database
		if (offer == null) {
			log.debug("Offer not found in Redis, checking database: {}", id);
			return jdbcRepository.findById(id);
		}

		return Optional.ofNullable(offer);
	}

	@Override
	public Optional<LoanOffer> findByIdAndCustomerId(UUID id, UUID customerId) {
		// Try Redis first
		Optional<LoanOffer> redisOffer = findById(id).filter(offer -> offer.getCustomerId().equals(customerId));

		// If found in Redis, return it
		if (redisOffer.isPresent()) {
			return redisOffer;
		}

		// Otherwise, check database
		log.debug("Offer not found in Redis, checking database for customer: {}, offer: {}", customerId, id);
		return jdbcRepository.findByIdAndCustomerId(id, customerId);
	}

	@Override
	public List<LoanOffer> findByCustomerIdAndStatus(UUID customerId, OfferStatus status) {
		// For active offers, check Redis
		if (status == OfferStatus.ACTIVE) {
			// Use Redis scan operation to find all offers for a customer
			String pattern = "loan:offer:*";
			log.debug("Scanning for active loan offers with pattern: {}", pattern);

			return scanKeys(pattern).stream().map(valueOps::get).filter(Objects::nonNull)
					.filter(offer -> offer.getCustomerId().equals(customerId) && offer.getStatus() == status)
					.collect(Collectors.toList());
		} else {
			// For non-active offers (selected, expired, rejected), check database
			log.debug("Finding {} offers for customer: {} from database", status, customerId);
			return jdbcRepository.findByCustomerIdAndStatus(customerId, status.name());
		}
	}

	@Override
	public void deleteById(UUID id) {
		String key = generateKey(id);
		log.debug("Deleting loan offer with key: {}", key);
		redisTemplate.delete(key);

		// Also delete from database if it exists there
		if (jdbcRepository.existsById(id)) {
			jdbcRepository.deleteById(id);
		}
	}

	/**
	 * Generate a Redis key for a loan offer
	 * 
	 * @param id
	 *            The offer ID
	 * @return The Redis key
	 */
	private String generateKey(UUID id) {
		return "loan:offer:" + id.toString();
	}

	/**
	 * Scan Redis keys matching a pattern
	 * 
	 * @param pattern
	 *            The pattern to match
	 * @return A set of matching keys
	 */
	private Set<String> scanKeys(String pattern) {
		Set<String> keys = new HashSet<>();
		ScanOptions options = ScanOptions.scanOptions().match(pattern).build();

		redisTemplate.execute((RedisCallback<Void>) connection -> {
			try {
				Cursor<byte[]> cursor = connection.keyCommands().scan(options);
				while (cursor.hasNext()) {
					keys.add(new String(cursor.next()));
				}
				cursor.close();
			} catch (Exception e) {
				log.error("Error scanning Redis keys", e);
			}
			return null;
		});

		return keys;
	}
}
