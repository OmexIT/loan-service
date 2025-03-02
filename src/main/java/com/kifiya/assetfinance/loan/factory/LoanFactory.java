package com.kifiya.assetfinance.loan.factory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.Period;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.kifiya.assetfinance.common.util.AccountNumberGenerator;
import com.kifiya.assetfinance.loan.enums.ChargeCalculationMethod;
import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.service.validation.ChargeTypeFeeMethodValidator;
import com.kifiya.assetfinance.loan.dto.LoanApplicationDto;
import com.kifiya.assetfinance.loan.dto.product.AmortizationMethod;
import com.kifiya.assetfinance.loan.dto.product.Charge;
import com.kifiya.assetfinance.loan.dto.product.LoanProduct;
import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanCharge;
import com.kifiya.assetfinance.loan.model.Repayment;
import com.kifiya.assetfinance.loan.service.RepaymentScheduleGenerator;

/**
 * Factory class responsible for creating loan instances
 */
@Component
public class LoanFactory {

	private final AccountNumberGenerator accountNumberGenerator;
	private final RepaymentScheduleGenerator equalInstallmentsScheduleGenerator;
	private final RepaymentScheduleGenerator equalPrincipalScheduleGenerator;
	private final ChargeTypeFeeMethodValidator feeMethodValidator;

	@Autowired
	public LoanFactory(AccountNumberGenerator accountNumberGenerator,
			RepaymentScheduleGenerator equalInstallmentsScheduleGenerator,
			RepaymentScheduleGenerator equalPrincipalScheduleGenerator,
			ChargeTypeFeeMethodValidator feeMethodValidator) {
		this.accountNumberGenerator = accountNumberGenerator;
		this.equalInstallmentsScheduleGenerator = equalInstallmentsScheduleGenerator;
		this.equalPrincipalScheduleGenerator = equalPrincipalScheduleGenerator;
		this.feeMethodValidator = feeMethodValidator;
	}

	/**
	 * Creates a new loan instance based on the loan application and product details
	 *
	 * @param application
	 *            The loan application data
	 * @param product
	 *            The loan product configuration
	 * @return A new loan instance
	 */
	public Loan createLoan(LoanApplicationDto application, LoanProduct product) {
		// Generate a unique loan ID
		UUID loanId = UUID.randomUUID();

		// Validate and set the principal amount
		BigDecimal principal = product.getPrincipal().validateAndDefault(application.getPrincipalAmount());

		// Validate the term in days
		Integer termInDays = validateTerm(application.getTermInDays(), product);

		// Set the disbursement date (default to today if not specified)
		LocalDate disbursementDate = application.getPreferredDisbursementDate() != null
				? application.getPreferredDisbursementDate()
				: LocalDate.now();

		// Calculate maturity date
		LocalDate maturityDate = disbursementDate.plus(Period.ofDays(termInDays));

		// Convert interest rate to appropriate period
		BigDecimal interestRate = convertInterestRate(product);

		// Create loan charges
		Set<LoanCharge> charges = createLoanCharges(loanId, product.getCharges());

		// Create the loan instance
		Loan loan = Loan.builder().id(loanId).customerId(application.getCustomerId()).productId(product.getProductId())
				.accountNumber(accountNumberGenerator.generateAccountNumber()).principal(principal)
				.interestRate(interestRate).termInDays(termInDays).disbursementDate(disbursementDate)
				.maturityDate(maturityDate).charges(charges).status(LoanStatus.PENDING_APPROVAL)
				.outstandingPrincipal(principal).outstandingInterest(BigDecimal.ZERO).totalOutstanding(principal)
				.outstandingFees(BigDecimal.ZERO).outstandingPenalties(BigDecimal.ZERO).completedInstallments(0)
				.remainingInstallments(termInDays).build();

		// Generate repayment schedule
		Set<Repayment> repaymentSchedule = new HashSet<>(generateRepaymentSchedule(loan, product));
		loan.setRepaymentSchedule(repaymentSchedule);

		// Set next payment due date
		if (!repaymentSchedule.isEmpty()) {
			loan.setNextPaymentDueDate(repaymentSchedule.stream().min(Comparator.comparing(Repayment::getDueDate))
					.map(r -> LocalDate.ofInstant(r.getDueDate(), ZoneId.systemDefault())).orElse(null));
		}

		return loan;
	}

	/**
	 * Validates the requested loan term against product constraints
	 *
	 * @param requestedTerm
	 *            The requested term in days
	 * @param product
	 *            The loan product
	 * @return A valid term in days
	 * @throws IllegalArgumentException
	 *             If the term is invalid
	 */
	private Integer validateTerm(Integer requestedTerm, LoanProduct product) {
		// Get the maximum term in days from the product duration
		int maxTermInDays = (int) product.getDuration().toDays();

		if (requestedTerm == null) {
			return maxTermInDays;
		}

		if (requestedTerm <= 0 || requestedTerm > maxTermInDays) {
			throw new IllegalArgumentException("Loan term must be between 1 and " + maxTermInDays + " days");
		}

		return requestedTerm;
	}

	/**
	 * Converts the product interest rate to the appropriate period
	 *
	 * @param product
	 *            The loan product
	 * @return The normalized interest rate
	 */
	private BigDecimal convertInterestRate(LoanProduct product) {
		// This is a simplified version - in a real annotation, you'd need more
		// complex conversion logic based on compounding frequency
		return product.getInterestRate().getRate();
	}

	/**
	 * Creates loan charges from the product charge definitions
	 *
	 * @param loanId
	 *            The loan ID
	 * @param productCharges
	 *            The product charge definitions
	 * @return A set of loan charges
	 */
	private Set<LoanCharge> createLoanCharges(UUID loanId, List<Charge> productCharges) {
		if (productCharges == null || productCharges.isEmpty()) {
			return new HashSet<>();
		}

		return productCharges.stream().map(charge -> {
			// Determine fee application method
			FeeApplicationMethod feeApplicationMethod = charge.getFeeApplicationMethod();
			if (feeApplicationMethod == null) {
				// Default to SEPARATE_PAYMENT if not specified
				feeApplicationMethod = FeeApplicationMethod.SEPARATE_PAYMENT;
			} else if (!feeMethodValidator.isValid(charge.getChargeTime(), feeApplicationMethod)) {
				// If invalid, use default for this charge time
				feeApplicationMethod = feeMethodValidator.getDefaultMethod(charge.getChargeTime());
			}

			// Create the loan charge with initial values
			LoanCharge loanCharge = LoanCharge.builder().id(UUID.randomUUID()).loanId(loanId).name(charge.getName())
					.chargeTime(charge.getChargeTime()).amount(charge.getAmount())
					.calculationMethod(charge.getCalculationMethod()).percentage(charge.getPercentage())
					.feeApplicationMethod(feeApplicationMethod).paid(false).waived(false).build();

			// If the charge has a calculation method and percentage, calculate the amount
			if (loanCharge.getCalculationMethod() != null && charge.getPercentage() != null) {
				// For flat charges, we'll use the amount directly from the product charge
				if (loanCharge.getCalculationMethod() != ChargeCalculationMethod.FLAT) {
					// For percentage-based charges, we'll calculate the amount when the loan is
					// disbursed
					// The actual calculation happens in LoanServiceImpl.applyDisbursementCharges
				}
			}

			return loanCharge;
		}).collect(Collectors.toSet());
	}

	/**
	 * Generates a repayment schedule based on the loan and product details
	 *
	 * @param loan
	 *            The loan instance
	 * @param product
	 *            The loan product
	 * @return A list of repayment installments
	 */
	private Set<Repayment> generateRepaymentSchedule(Loan loan, LoanProduct product) {
		// Choose the appropriate schedule generator based on amortization method
		RepaymentScheduleGenerator generator;

		if (product.getAmortizationMethod() == AmortizationMethod.EQUAL_INSTALLMENTS) {
			generator = equalInstallmentsScheduleGenerator;
		} else if (product.getAmortizationMethod() == AmortizationMethod.EQUAL_PRINCIPAL) {
			generator = equalPrincipalScheduleGenerator;
		} else {
			throw new UnsupportedOperationException(
					"Unsupported amortization method: " + product.getAmortizationMethod());
		}

		return generator.generateSchedule(loan);
	}
}
