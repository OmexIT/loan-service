package com.kifiya.assetfinance.loan.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.kifiya.assetfinance.loan.service.IdempotencyManager;
import com.kifiya.assetfinance.loan.service.impl.InMemoryIdempotencyManager;

/**
 * Configuration for idempotency management
 */
@Configuration
public class IdempotencyConfig {

	/**
	 * Creates an in-memory idempotency manager
	 * 
	 * @return The idempotency manager
	 */
	@Bean
	@Primary
	public IdempotencyManager idempotencyManager() {
		return new InMemoryIdempotencyManager();
	}
}
