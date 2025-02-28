package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.model.InterestCalculationRecord;
import com.kifiya.assetfinance.loan.service.InterestCalculationStrategy;

/**
 * Implementation of the flat rate interest calculation strategy. In this
 * method, interest is calculated on the original principal amount for the
 * entire loan term, regardless of any repayments made.
 */
@Component
public class FlatRateInterestCalculationStrategy implements InterestCalculationStrategy {

	private static final String CALCULATION_METHOD = "FLAT_RATE";
	private static final int DAYS_IN_YEAR = 365;
	private static final int SCALE = 6;

	@Override
	public InterestCalculationRecord calculateInterest(UUID loanId, BigDecimal principal, BigDecimal interestRate,
			LocalDate fromDate, LocalDate toDate, LocalDate calculationDate) {

		BigDecimal interestAmount = previewInterestAmount(principal, interestRate, fromDate, toDate);

		return InterestCalculationRecord.create(loanId, calculationDate, fromDate, toDate, principal, interestRate,
				interestAmount, CALCULATION_METHOD);
	}

	@Override
	public String getCalculationMethod() {
		return CALCULATION_METHOD;
	}

	@Override
	public BigDecimal previewInterestAmount(BigDecimal principal, BigDecimal interestRate, LocalDate fromDate,
			LocalDate toDate) {

		// Calculate number of days in the period
		long daysInPeriod = ChronoUnit.DAYS.between(fromDate, toDate);

		// Convert annual interest rate to daily rate
		BigDecimal dailyRate = interestRate.divide(BigDecimal.valueOf(DAYS_IN_YEAR), SCALE, RoundingMode.HALF_UP);

		// Calculate interest amount: principal * daily rate * days in period
		return principal.multiply(dailyRate).multiply(BigDecimal.valueOf(daysInPeriod)).setScale(SCALE,
				RoundingMode.HALF_UP);
	}
}
