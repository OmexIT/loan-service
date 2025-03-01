package com.kifiya.assetfinance.loan.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jdbc.repository.config.EnableJdbcAuditing;

/**
 * Configuration class that enables Spring Data JDBC auditing.
 * This allows Spring to automatically populate the audit fields in entities.
 */
@Configuration
@EnableJdbcAuditing
public class JdbcAuditingConfiguration {
    // Configuration for auditing
}
