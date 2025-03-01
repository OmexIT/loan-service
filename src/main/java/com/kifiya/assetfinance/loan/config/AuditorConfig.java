package com.kifiya.assetfinance.loan.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

/**
 * Configuration class that provides an AuditorAware implementation.
 * This is used to determine the current user for auditing purposes.
 */
@Configuration
public class AuditorConfig {

    /**
     * Provides an AuditorAware implementation that gets the current user from the
     * security context.
     * If no user is authenticated, it returns "system" as the default user.
     *
     * @return An AuditorAware implementation
     */
    @Bean
    public AuditorAware<String> auditorProvider() {
        return () -> Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .filter(Authentication::isAuthenticated)
                .map(authentication -> {
                    if (authentication.getPrincipal() instanceof UserDetails) {
                        return ((UserDetails) authentication.getPrincipal()).getUsername();
                    }
                    return authentication.getName();
                })
                .or(() -> Optional.of("system"));
    }
}
