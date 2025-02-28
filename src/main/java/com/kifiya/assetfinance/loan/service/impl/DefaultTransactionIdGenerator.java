package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.enums.TransactionType;
import com.kifiya.assetfinance.loan.service.TransactionIdGenerator;

import lombok.extern.slf4j.Slf4j;

/**
 * Default implementation of the transaction ID generator
 */
@Slf4j
@Component
public class DefaultTransactionIdGenerator implements TransactionIdGenerator {

	@Override
	public String generateTransactionId(UUID loanId, TransactionType type, BigDecimal amount) {
		String input = loanId.toString() + "|" + type.name() + "|" + amount.toPlainString();
		return generateHash(input);
	}

	@Override
	public String generateScheduleRecalculationId(UUID loanId, int version, String reason) {
		String input = loanId.toString() + "|schedule|" + version + "|" + reason;
		return generateHash(input);
	}

	/**
	 * Generates a hash for the given input
	 * 
	 * @param input
	 *            The input string
	 * @return The hash
	 */
	private String generateHash(String input) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
			return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
		} catch (NoSuchAlgorithmException e) {
			log.error("Error generating hash", e);
			// Fallback to a simple hash
			return String.valueOf(input.hashCode());
		}
	}
}
