package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.dto.CustomerProfileDto;
import com.kifiya.assetfinance.loan.dto.LoanOfferCalculationResult;
import com.kifiya.assetfinance.loan.dto.OfferParameters;
import com.kifiya.assetfinance.loan.dto.product.Charge;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.service.RepaymentCalculationStrategy;

import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of the repayment calculation strategy for equal installments
 * (EMI)
 */
@Slf4j
@Component("equalInstallments")
public class EqualInstallmentsCalculationStrategy implements RepaymentCalculationStrategy {

	private static final int SCALE = 4;
	private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;
	private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
	private static final BigDecimal DAYS_IN_MONTH = new BigDecimal("30");
	private static final BigDecimal DAYS_IN_YEAR = new BigDecimal("365");

	@Override
	public LoanOfferCalculationResult calculateOffer(CustomerProfileDto profile, LoanProduct product,
			OfferParameters params) {
		log.debug("Calculating equal installments offer for customer: {}, product: {}", profile.getCustomerId(),
				product.getProductId());

		// Determine principal amount
		BigDecimal principal = determineAmount(params.getRequestedAmount(), product);

		// Determine payment frequency and number of installments
		String frequency = determineFrequency(params.getPreferredFrequency(), product);
		int installments = determineInstallments(params.getPreferredTerm(), frequency, product);

		// Calculate interest rate per period
		BigDecimal annualInterestRate = product.getInterestRate().getRate();
		BigDecimal periodInterestRate = calculatePeriodInterestRate(annualInterestRate, frequency);

		// Calculate EMI using formula: P * r * (1 + r)^n / ((1 + r)^n - 1)
		BigDecimal emi = calculateEMI(principal, periodInterestRate, installments);

		// Calculate service fee
		BigDecimal serviceFeePercentage = determineServiceFee(profile, product);
		BigDecimal totalServiceFee = principal.multiply(serviceFeePercentage).divide(ONE_HUNDRED, SCALE, ROUNDING_MODE);

		// Calculate total cost
		BigDecimal totalRepayments = emi.multiply(BigDecimal.valueOf(installments));
		BigDecimal totalInterest = totalRepayments.subtract(principal);
		BigDecimal totalCost = totalRepayments.add(totalServiceFee);

		// Determine payment start date (default to 30 days from now)
		LocalDate paymentStartDate = LocalDate.now().plusDays(30);

		return LoanOfferCalculationResult.builder().paymentFrequency(frequency).numberOfInstallments(installments)
				.totalCost(totalCost).repaymentAmount(emi).serviceFeePercentage(serviceFeePercentage)
				.interestRatePercentage(annualInterestRate).paymentStartDate(paymentStartDate)
				.principalAmount(principal).totalInterest(totalInterest).totalFees(totalServiceFee).build();
	}

	/**
	 * Determine the loan amount based on requested amount and product constraints
	 */
	private BigDecimal determineAmount(BigDecimal requestedAmount, LoanProduct product) {
		BigDecimal minAmount = product.getPrincipal().getMinAmount();
		BigDecimal maxAmount = product.getPrincipal().getMaxAmount();
		BigDecimal defaultAmount = product.getPrincipal().getDefaultAmount();

		if (requestedAmount == null) {
			return defaultAmount;
		}

		if (requestedAmount.compareTo(minAmount) < 0) {
			return minAmount;
		}

		if (requestedAmount.compareTo(maxAmount) > 0) {
			return maxAmount;
		}

		return requestedAmount;
	}

	/**
	 * Determine payment frequency based on preference and product constraints
	 */
	private String determineFrequency(String preferredFrequency, LoanProduct product) {
		// Default to product's repayment frequency if no preference
		if (preferredFrequency == null || preferredFrequency.isEmpty()) {
			return product.getRepaymentFrequency();
		}

		// For simplicity, we'll just use the preferred frequency
		// In a real annotation, you'd validate against supported frequencies
		return preferredFrequency;
	}

	/**
	 * Determine number of installments based on term and frequency
	 */
	private int determineInstallments(Integer preferredTerm, String frequency, LoanProduct product) {
		// If no preferred term, use product's default duration
		if (preferredTerm == null) {
			return calculateInstallmentsFromDuration(product.getDuration().toDays(), frequency);
		}

		// Validate against min/max duration
		long minDays = product.getMinDuration() != null ? product.getMinDuration().toDays() : 0;
		long maxDays = product.getMaxDuration() != null
				? product.getMaxDuration().toDays()
				: product.getDuration().toDays();

		long termDays = preferredTerm;
		if (termDays < minDays) {
			termDays = minDays;
		} else if (termDays > maxDays) {
			termDays = maxDays;
		}

		return calculateInstallmentsFromDuration(termDays, frequency);
	}

	/**
	 * Calculate number of installments based on duration and frequency
	 */
	private int calculateInstallmentsFromDuration(long durationDays, String frequency) {
		int daysPerPeriod;

		switch (frequency.toUpperCase()) {
			case "DAILY" :
				daysPerPeriod = 1;
				break;
			case "WEEKLY" :
				daysPerPeriod = 7;
				break;
			case "BIWEEKLY" :
				daysPerPeriod = 14;
				break;
			case "MONTHLY" :
				daysPerPeriod = 30;
				break;
			case "QUARTERLY" :
				daysPerPeriod = 90;
				break;
			default :
				daysPerPeriod = 30; // Default to monthly
		}

		return (int) Math.ceil((double) durationDays / daysPerPeriod);
	}

	/**
	 * Calculate interest rate per period based on annual rate and frequency
	 */
	private BigDecimal calculatePeriodInterestRate(BigDecimal annualRate, String frequency) {
		BigDecimal periodsPerYear;

		switch (frequency.toUpperCase()) {
			case "DAILY" :
				periodsPerYear = DAYS_IN_YEAR;
				break;
			case "WEEKLY" :
				periodsPerYear = DAYS_IN_YEAR.divide(BigDecimal.valueOf(7), SCALE, ROUNDING_MODE);
				break;
			case "BIWEEKLY" :
				periodsPerYear = DAYS_IN_YEAR.divide(BigDecimal.valueOf(14), SCALE, ROUNDING_MODE);
				break;
			case "MONTHLY" :
				periodsPerYear = BigDecimal.valueOf(12);
				break;
			case "QUARTERLY" :
				periodsPerYear = BigDecimal.valueOf(4);
				break;
			default :
				periodsPerYear = BigDecimal.valueOf(12); // Default to monthly
		}

		// Convert annual rate to period rate
		return annualRate.divide(ONE_HUNDRED, SCALE, ROUNDING_MODE).divide(periodsPerYear, SCALE, ROUNDING_MODE);
	}

	/**
	 * Calculate EMI using the formula: P * r * (1 + r)^n / ((1 + r)^n - 1)
	 */
	private BigDecimal calculateEMI(BigDecimal principal, BigDecimal periodRate, int installments) {
		// Handle edge case of zero interest rate
		if (periodRate.compareTo(BigDecimal.ZERO) == 0) {
			return principal.divide(BigDecimal.valueOf(installments), SCALE, ROUNDING_MODE);
		}

		// Calculate (1 + r)^n
		BigDecimal onePlusRate = BigDecimal.ONE.add(periodRate);
		BigDecimal onePlusRatePowN = onePlusRate.pow(installments);

		// Calculate numerator: P * r * (1 + r)^n
		BigDecimal numerator = principal.multiply(periodRate).multiply(onePlusRatePowN);

		// Calculate denominator: (1 + r)^n - 1
		BigDecimal denominator = onePlusRatePowN.subtract(BigDecimal.ONE);

		// Calculate EMI
		return numerator.divide(denominator, SCALE, ROUNDING_MODE);
	}

	/**
	 * Determine service fee based on customer profile and product
	 */
	private BigDecimal determineServiceFee(CustomerProfileDto profile, LoanProduct product) {
		// If the product has no charges, return 0%
		if (product.getCharges() == null || product.getCharges().isEmpty()) {
			return BigDecimal.ZERO;
		}

		// Calculate total percentage from all applicable charges
		BigDecimal totalPercentage = BigDecimal.ZERO;

		for (Charge charge : product.getCharges()) {
			// Only consider charges with a percentage value
			if (charge.getPercentage() != null && charge.getPercentage().compareTo(BigDecimal.ZERO) > 0) {
				// For now, we'll consider all charges as service fees
				// In a real implementation, you might want to filter by charge type or other
				// criteria
				totalPercentage = totalPercentage.add(charge.getPercentage());
			}
		}

		return totalPercentage;
	}
}
