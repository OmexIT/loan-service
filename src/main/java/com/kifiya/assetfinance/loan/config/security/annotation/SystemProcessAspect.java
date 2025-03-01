package com.kifiya.assetfinance.loan.config.security.annotation;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Slf4j
@Aspect
@Component
public class SystemProcessAspect {

	@Around("@annotation(com.kifiya.assetfinance.loan.config.security.annotation.SystemProcess)")
	public Object authenticateSystemProcessIfRequired(final ProceedingJoinPoint joinPoint) throws Throwable {
		log.debug("Authenticating System Process if no Authentication is present in the SecurityContextHolder");

		final var systemAuthenticationRequired = SecurityContextHolder.getContext().getAuthentication() == null;
		log.debug("System authentication required: {}", systemAuthenticationRequired);

		List<SimpleGrantedAuthority> authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_SYSTEM"));

		UserDetails systemUser = new User("annotation", "", authorities);
		// Create an authentication object for the annotation user
		Authentication authentication = new UsernamePasswordAuthenticationToken(systemUser, null, authorities);

		log.debug("Created annotation auth otp: [{}]", authentication);

		SecurityContextHolder.getContext().setAuthentication(authentication);
		log.debug("System auth otp set the as the SecurityContextHolder authentication.");

		try {
			return joinPoint.proceed();
		} finally {
			if (systemAuthenticationRequired) {
				log.debug("Clearing SecurityContextHolder from System principal.");
				SecurityContextHolder.clearContext();
			} else {
				log.debug(
						"SecurityContextHolder not cleared from System principal as System authentication was not required");
			}
		}
	}
}
