package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.loan.enums.RepaymentStatus;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.Repayment;
import com.kifiya.assetfinance.loan.service.RepaymentScheduleGenerator;

/**
 * Generates a repayment schedule with equal installment amounts (EMI)
 */
@Component("equalInstallmentsScheduleGenerator")
public class EqualInstallmentsScheduleGenerator implements RepaymentScheduleGenerator {

	private static final int SCALE = 2;
	private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;

	@Override
	public Set<Repayment> generateSchedule(Loan loan) {
		List<Repayment> repayments = new ArrayList<>();

		// Get loan parameters
		BigDecimal principal = loan.getPrincipal();
		BigDecimal dailyInterestRate = loan.getInterestRate().divide(BigDecimal.valueOf(365 * 100), 10,
				RoundingMode.HALF_UP);
		int termInDays = loan.getTermInDays();
		int numberOfInstallments = (int) Math.ceil(termInDays / 30.0); // Convert days to approximate months
		LocalDate disbursementDate = LocalDate.from(loan.getDisbursementDate());

		// Calculate equal installment amount using the formula:
		// EMI = P * r * (1 + r)^n / ((1 + r)^n - 1)
		// where P is principal, r is daily interest rate, n is number of days
		BigDecimal onePlusRate = BigDecimal.ONE.add(dailyInterestRate);
		BigDecimal onePlusRatePowerN = onePlusRate.pow(termInDays);

		BigDecimal emi = principal.multiply(dailyInterestRate).multiply(onePlusRatePowerN)
				.divide(onePlusRatePowerN.subtract(BigDecimal.ONE), SCALE, ROUNDING_MODE);

		// Initialize remaining principal
		BigDecimal remainingPrincipal = principal;

		// Generate installments
		for (int i = 1; i <= numberOfInstallments; i++) {
			// Calculate interest for this period (30 days worth of interest)
			BigDecimal interest = remainingPrincipal.multiply(dailyInterestRate.multiply(BigDecimal.valueOf(30)))
					.setScale(SCALE, ROUNDING_MODE);

			// Calculate principal for this period
			BigDecimal principalForPeriod;

			// For the last installment, adjust principal to ensure it exactly matches the
			// remaining principal
			if (i == numberOfInstallments) {
				principalForPeriod = remainingPrincipal;
				// Adjust EMI for the last installment to account for rounding errors
				emi = principalForPeriod.add(interest);
			} else {
				principalForPeriod = emi.subtract(interest).setScale(SCALE, ROUNDING_MODE);

				// Ensure principal doesn't exceed remaining principal due to rounding
				if (principalForPeriod.compareTo(remainingPrincipal) > 0) {
					principalForPeriod = remainingPrincipal;
					emi = principalForPeriod.add(interest);
				}
			}

			// Calculate due date (one month after previous due date or disbursement date)
			LocalDate dueDate = i == 1
					? disbursementDate.plusDays(30)
					: repayments.get(i - 2).getDueDate().plusDays(30);

			// Create repayment installment
			Repayment repayment = Repayment.builder().id(UUID.randomUUID()).loanId(loan.getId()).installmentNumber(i)
					.dueDate(dueDate).principalAmount(principalForPeriod).interestAmount(interest)
					.feeAmount(BigDecimal.ZERO).penaltyAmount(BigDecimal.ZERO)
					.totalAmount(principalForPeriod.add(interest)).outstandingAmount(principalForPeriod.add(interest))
					.status(RepaymentStatus.PENDING).build();
			repayment.initialize();

			repayments.add(repayment);

			// Update remaining principal
			remainingPrincipal = remainingPrincipal.subtract(principalForPeriod);
		}

		return new HashSet<>(repayments);
	}

	@Override
	public Set<Repayment> generateSchedule(Loan loan, LocalDate startDate, Integer termInDays, BigDecimal principal,
			BigDecimal interest) {
		// Create a copy of the loan with modified parameters
		Loan modifiedLoan = Loan.builder().id(loan.getId()).disbursementDate(startDate).termInDays(termInDays)
				.principal(principal).interestRate(interest).build();

		return generateSchedule(modifiedLoan);
	}

	@Override
	public Set<Repayment> generateRemainingSchedule(Loan loan, LocalDate startDate, int remainingInstallments,
			BigDecimal outstandingPrincipal, BigDecimal outstandingInterest) {
		// Create a copy of the loan with modified parameters for remaining schedule
		Loan modifiedLoan = Loan.builder().id(loan.getId()).disbursementDate(startDate)
				.termInDays(remainingInstallments * 30) // Approximate days based on installments
				.principal(outstandingPrincipal).interestRate(loan.getInterestRate()).build();

		return generateSchedule(modifiedLoan);
	}

	@Override
	public boolean appliesTo(Loan loan) {
		// This generator applies to loans with equal installments amortization method
		return "EQUAL_INSTALLMENTS".equals(loan.getAmortizationMethod());
	}
}
