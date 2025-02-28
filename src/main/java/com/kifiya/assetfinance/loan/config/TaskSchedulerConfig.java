package com.kifiya.assetfinance.loan.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

/**
 * Configuration for the db-scheduler
 */
@Configuration
@ConditionalOnProperty(name = "db-scheduler.enabled", havingValue = "true", matchIfMissing = true)
@PropertySource("classpath:db-scheduler.properties")
public class TaskSchedulerConfig {
	// Configuration is done through properties
}
