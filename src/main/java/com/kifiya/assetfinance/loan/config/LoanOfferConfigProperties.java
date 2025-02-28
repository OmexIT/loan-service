package com.kifiya.assetfinance.loan.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

/**
 * Configuration properties for loan offers
 */
@Setter
@Getter
@Component
@ConfigurationProperties(prefix = "loan.offers")
public class LoanOfferConfigProperties {

	/**
	 * Maximum number of active offers a user can have at the same time
	 */
	private int maxActiveOffers = 5; // Default value is 5

	/**
	 * Expiration time for offers in minutes
	 */
	private int expirationMinutes = 1440; // 24 hours by default
}
