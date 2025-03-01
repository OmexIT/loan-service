package com.kifiya.assetfinance.loan.config;

import com.kifiya.assetfinance.common.model.Auditable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jdbc.repository.config.EnableJdbcAuditing;
import org.springframework.data.relational.core.mapping.event.BeforeConvertCallback;

import java.time.Instant;

@Configuration
@EnableJdbcAuditing
public class JdbcAuditingConfiguration {

	private final AuditorAware<String> auditorProvider;

	public JdbcAuditingConfiguration(AuditorAware<String> auditorProvider) {
		this.auditorProvider = auditorProvider;
	}

	/**
	 * Provides a callback that runs before an entity is converted to a database
	 * record. This ensures all auditable fields are populated for all entities in
	 * an aggregate.
	 *
	 * @return A BeforeConvertCallback that handles auditing
	 */
	@Bean
	public BeforeConvertCallback<Object> auditingCallback() {
		return entity -> {
			// Check if this entity is using our auditable base class
			if (entity instanceof Auditable) {
				@SuppressWarnings("unchecked")
				Auditable<String> auditable = (Auditable<String>) entity;

				String auditor = auditorProvider.getCurrentAuditor()
						.orElseThrow(() -> new IllegalStateException("No authenticated user found"));
				Instant now = Instant.now();

				if (auditable.getCreatedOn() == null) {
					auditable.setCreatedOn(now);
					auditable.setCreatedBy(auditor);
				}

				auditable.setLastModifiedOn(now);
				auditable.setLastModifiedBy(auditor);
			}

			return entity;
		};
	}
}