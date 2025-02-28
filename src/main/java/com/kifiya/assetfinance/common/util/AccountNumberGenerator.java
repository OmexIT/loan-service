package com.kifiya.assetfinance.common.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

/**
 * Utility class for generating account numbers
 */
@Component
public class AccountNumberGenerator {

	private static final String ACCOUNT_PREFIX = "LN";
	private static final int ACCOUNT_NUMBER_LENGTH = 10;
	private static final Random RANDOM = new Random();
	private static final AtomicInteger SEQUENCE = new AtomicInteger(1);
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyMMdd");

	/**
	 * Generates a unique account number for a loan
	 *
	 * @return The generated account number
	 */
	public String generateAccountNumber() {
		StringBuilder sb = new StringBuilder(ACCOUNT_PREFIX);

		// Add date component
		sb.append(LocalDateTime.now().format(DATE_FORMAT));

		// Add sequence number
		String sequence = String.format("%04d", SEQUENCE.getAndIncrement());
		sb.append(sequence);

		// If length is still not met, add random digits
		while (sb.length() < ACCOUNT_NUMBER_LENGTH) {
			sb.append(RANDOM.nextInt(10));
		}

		return sb.toString();
	}

	/**
	 * Validates an account number
	 *
	 * @param accountNumber
	 *            The account number to validate
	 * @return true if valid, false otherwise
	 */
	public boolean isValidAccountNumber(String accountNumber) {
		if (accountNumber == null || accountNumber.length() != ACCOUNT_NUMBER_LENGTH) {
			return false;
		}

		if (!accountNumber.startsWith(ACCOUNT_PREFIX)) {
			return false;
		}

		// Check if the rest is numeric
		try {
			Long.parseLong(accountNumber.substring(ACCOUNT_PREFIX.length()));
			return true;
		} catch (NumberFormatException e) {
			return false;
		}
	}
}
