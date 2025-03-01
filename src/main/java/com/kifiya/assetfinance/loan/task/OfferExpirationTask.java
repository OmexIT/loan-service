package com.kifiya.assetfinance.loan.task;

import java.time.LocalDate;
import java.util.List;

import com.kifiya.assetfinance.loan.config.security.annotation.SystemProcess;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.enums.OfferStatus;
import com.kifiya.assetfinance.loan.model.LoanOffer;
import com.kifiya.assetfinance.loan.repository.LoanOfferRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Scheduled task to expire loan offers that have passed their expiry date
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OfferExpirationTask {

	private final LoanOfferRepository offerRepository;

	/**
	 * Runs every hour to check for expired offers Note: Redis TTL will
	 * automatically remove expired offers from Redis, but we still need to update
	 * the status of offers in the database
	 */
	@SystemProcess
	@Scheduled(cron = "0 0 * * * *") // Every hour
	public void expireOffers() {
		log.info("Running offer expiration task");

		// Get all active offers
		List<LoanOffer> activeOffers = offerRepository.findByCustomerIdAndStatus(null, OfferStatus.ACTIVE);

		// Get current date
		LocalDate now = LocalDate.now();

		// Count of expired offers
		int expiredCount = 0;

		// Check each offer
		for (LoanOffer offer : activeOffers) {
			if (offer.getExpiryDate().isBefore(now)) {
				log.debug("Expiring offer: {}", offer.getId());

				// Update status
				offer.setStatus(OfferStatus.EXPIRED);

				// Save to repository (this will update Redis and persist to database)
				offerRepository.save(offer);

				expiredCount++;
			}
		}

		log.info("Expired {} offers", expiredCount);
	}
}
