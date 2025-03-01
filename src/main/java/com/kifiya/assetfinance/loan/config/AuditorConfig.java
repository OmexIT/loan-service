package com.kifiya.assetfinance.loan.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

/**
 * Configuration class that provides an AuditorAware implementation. This is
 * used to determine the current user for auditing purposes.
 */
@Configuration
public class AuditorConfig {

	/**
	 * Provides an AuditorAware implementation that gets the current user from the
	 * security context. Throws an exception if no user is authenticated.
	 *
	 * @return An AuditorAware implementation
	 * @throws IllegalStateException
	 *             if no user is authenticated
	 */
	@Bean
	public AuditorAware<String> auditorProvider() {
		return () -> {
			Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

			if (authentication == null || !authentication.isAuthenticated()) {
				throw new IllegalStateException("No authenticated user found");
			}
			String username;
			if (authentication.getPrincipal() instanceof UserDetails userDetails) {
				username = userDetails.getUsername();
			} else {
				username = authentication.getName();
			}

			return Optional.of(username);
		};
	}
}