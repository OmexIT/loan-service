package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

import com.kifiya.assetfinance.loan.model.LoanTransaction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kifiya.assetfinance.common.enums.ErrorCode;
import com.kifiya.assetfinance.common.exception.ResourceNotFoundException;
import com.kifiya.assetfinance.loan.config.LoanProductConfigProperties;
import com.kifiya.assetfinance.loan.dto.LoanApplicationDto;
import com.kifiya.assetfinance.loan.dto.LoanDetailsDto;
import com.kifiya.assetfinance.loan.dto.transaction.CreateTransactionRequest;
import com.kifiya.assetfinance.loan.dto.transaction.LoanTransactionDto;
import com.kifiya.assetfinance.loan.dto.transaction.TransactionHistoryFilters;
import com.kifiya.assetfinance.loan.dto.transaction.TransactionHistoryResponse;
import com.kifiya.assetfinance.loan.enums.ChargeCalculationMethod;
import com.kifiya.assetfinance.loan.enums.ChargeTime;
import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;
import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.enums.RepaymentStatus;
import com.kifiya.assetfinance.loan.enums.TransactionType;
import com.kifiya.assetfinance.loan.exception.LoanProcessingException;
import com.kifiya.assetfinance.loan.factory.FeeApplicationStrategyFactory;
import com.kifiya.assetfinance.loan.factory.LoanFactory;
import com.kifiya.assetfinance.loan.mapper.LoanMapper;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanCharge;
import com.kifiya.assetfinance.loan.model.Repayment;
import com.kifiya.assetfinance.loan.repository.LoanRepository;
import com.kifiya.assetfinance.loan.service.LoanEligibilityService;
import com.kifiya.assetfinance.loan.service.LoanService;
import com.kifiya.assetfinance.loan.service.LoanTransactionService;

import lombok.RequiredArgsConstructor;

/**
 * Implementation of the loan service
 */
@Service
@RequiredArgsConstructor
public class LoanServiceImpl implements LoanService {

	private static final String UNKNOWN_PRODUCT = "Unknown Product";

	private final LoanRepository loanRepository;
	private final LoanProductConfigProperties loanProductConfig;
	private final LoanFactory loanFactory;
	private final LoanEligibilityService eligibilityService;
	private final LoanTransactionService transactionService;
	private final LoanMapper loanMapper;
	private final FeeApplicationStrategyFactory feeApplicationStrategyFactory;

	@Override
	@Transactional
	public LoanDetailsDto applyForLoan(LoanApplicationDto application) {
		// Validate application
		if (application.getCustomerId() == null || application.getProductId() == null) {
			throw new IllegalArgumentException("Customer ID and Product ID are required");
		}

		// Get loan product
		var product = loanProductConfig.getProductById(application.getProductId());
		if (product == null) {
			throw new ResourceNotFoundException("Loan product not found with ID: " + application.getProductId());
		}

		// Check eligibility (skip if application is from offer acceptance)
		if (!application.isFromOfferAcceptance()) {
			boolean isEligible = eligibilityService.checkEligibility(application, product);
			if (!isEligible) {
				throw new LoanProcessingException("Customer is not eligible for this loan product",
						ErrorCode.INELIGIBLE_CUSTOMER);
			}
		}

		// Create and save loan (child entities will be saved automatically through the
		// aggregate root)
		Loan loan = loanFactory.createLoan(application, product);
		loan = loanRepository.save(loan);

		return convertToLoanDetailsDto(loan, product.getName());
	}

	@Override
	@Transactional
	public LoanDetailsDto approveLoan(UUID loanId) {
		Loan loan = getLoanEntityById(loanId);

		// Validate current status
		if (loan.getStatus() != LoanStatus.PENDING_APPROVAL) {
			throw new LoanProcessingException("Cannot approve loan with status: " + loan.getStatus(),
					ErrorCode.INVALID_LOAN_STATUS);
		}

		// Update status
		loan.setStatus(LoanStatus.APPROVED);
		loan = loanRepository.save(loan);

		// Get product name
		var product = loanProductConfig.getProductById(loan.getProductId());

		return convertToLoanDetailsDto(loan, product.getName());
	}

	@Override
	@Transactional
	public LoanDetailsDto disburseLoan(UUID loanId, Instant disbursementDate) {
		Loan loan = getLoanEntityById(loanId);

		// Validate current status
		if (loan.getStatus() != LoanStatus.APPROVED) {
			throw new LoanProcessingException("Cannot disburse loan with status: " + loan.getStatus(),
					ErrorCode.INVALID_LOAN_STATUS);
		}

		// Set disbursement date if provided
		if (disbursementDate != null) {
			LocalDate disbursementLocalDate = LocalDate.ofInstant(disbursementDate, ZoneId.systemDefault());
			loan.setDisbursementDate(disbursementLocalDate);
			loan.setMaturityDate(disbursementLocalDate.plus(Period.ofDays(loan.getTermInDays())));

			// Recalculate repayment schedule
			Set<Repayment> updatedSchedule = recalculateScheduleDates(loan.getRepaymentSchedule(), disbursementDate);

			// Find first repayment due date
			Instant firstDueDateInstant = updatedSchedule.stream()
					.min(Comparator.comparing(Repayment::getInstallmentNumber)).map(Repayment::getDueDate).orElse(null);
			LocalDate firstDueDate = firstDueDateInstant != null
					? LocalDate.ofInstant(firstDueDateInstant, ZoneId.systemDefault())
					: null;

			// Update loan
			loan.setRepaymentSchedule(updatedSchedule);
			if (firstDueDate != null) {
				loan.setNextPaymentDueDate(firstDueDate);
			}
		} else {
			disbursementDate = Instant.now();
		}

		// Apply disbursement charges
		applyDisbursementCharges(loan);

		// Create disbursement transaction
		LoanTransaction transaction = LoanTransaction.builder().id(UUID.randomUUID()).loanId(loan.getId())
				.type(TransactionType.DISBURSEMENT).transactionDate(disbursementDate).amount(loan.getPrincipal())
				.principalPortion(loan.getPrincipal()).notes("Loan disbursement")
				.outstandingPrincipal(loan.getPrincipal()).outstandingInterest(BigDecimal.ZERO).build();
		transaction.initialize();

		// Update status
		loan.addTransaction(transaction);
		loan.setStatus(LoanStatus.ACTIVE);
		loan = loanRepository.save(loan);

		// Get product name
		var product = loanProductConfig.getProductById(loan.getProductId());
		String productName = product != null ? product.getName() : UNKNOWN_PRODUCT;

		return convertToLoanDetailsDto(loan, productName);
	}

	@Override
	@Transactional
	public LoanDetailsDto recordRepayment(UUID loanId, BigDecimal amount, ZonedDateTime paymentDate) {
		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new IllegalArgumentException("Payment amount must be greater than zero");
		}

		Loan loan = getLoanEntityById(loanId);

		// Validate loan status
		if (loan.getStatus() != LoanStatus.ACTIVE) {
			throw new LoanProcessingException("Cannot record payment for loan with status: " + loan.getStatus(),
					ErrorCode.INVALID_LOAN_STATUS);
		}

		// Use current date if payment date not provided
		Instant actualPaymentInstant = paymentDate != null ? paymentDate.toInstant() : Instant.now();
		LocalDate actualPaymentDate = LocalDate.ofInstant(actualPaymentInstant, ZoneId.systemDefault());

		// Get outstanding repayments sorted by due date
		List<Repayment> outstandingRepayments = loan.getRepaymentSchedule().stream()
				.filter(r -> r.getStatus() != RepaymentStatus.PAID && r.getStatus() != RepaymentStatus.WAIVED)
				.sorted(Comparator.comparing(Repayment::getDueDate)).toList();

		if (outstandingRepayments.isEmpty()) {
			throw new LoanProcessingException("No outstanding repayments found for this loan",
					ErrorCode.NO_OUTSTANDING_REPAYMENTS);
		}

		// Apply payment to repayments
		BigDecimal remainingAmount = amount;
		Set<Repayment> updatedRepayments = new HashSet<>();
		Set<UUID> affectedRepaymentIds = new HashSet<>();

		BigDecimal principalPaid = BigDecimal.ZERO;
		BigDecimal interestPaid = BigDecimal.ZERO;
		BigDecimal feesPaid = BigDecimal.ZERO;
		BigDecimal penaltiesPaid = BigDecimal.ZERO;

		for (Repayment repayment : outstandingRepayments) {
			if (remainingAmount.compareTo(BigDecimal.ZERO) <= 0) {
				break;
			}

			BigDecimal outstandingForInstallment = repayment.getOutstandingAmount();
			affectedRepaymentIds.add(repayment.getId());

			// If remaining amount covers the entire outstanding amount
			if (remainingAmount.compareTo(outstandingForInstallment) >= 0) {
				principalPaid = principalPaid.add(repayment.getPrincipalAmount());
				interestPaid = interestPaid.add(repayment.getInterestAmount());
				feesPaid = feesPaid.add(repayment.getFeeAmount());
				penaltiesPaid = penaltiesPaid.add(repayment.getPenaltyAmount());

				repayment.setPaidAmount(repayment.getPaidAmount().add(outstandingForInstallment));
				repayment.setOutstandingAmount(BigDecimal.ZERO);
				repayment.setStatus(RepaymentStatus.PAID);
				repayment.setPaidDate(actualPaymentInstant);

				remainingAmount = remainingAmount.subtract(outstandingForInstallment);
			} else {
				// Calculate proportional allocation for partial payment
				BigDecimal ratio = remainingAmount.divide(outstandingForInstallment, 4, java.math.RoundingMode.HALF_UP);

				BigDecimal principalPortion = repayment.getPrincipalAmount().multiply(ratio);
				BigDecimal interestPortion = repayment.getInterestAmount().multiply(ratio);
				BigDecimal feePortion = repayment.getFeeAmount().multiply(ratio);
				BigDecimal penaltyPortion = repayment.getPenaltyAmount().multiply(ratio);

				principalPaid = principalPaid.add(principalPortion);
				interestPaid = interestPaid.add(interestPortion);
				feesPaid = feesPaid.add(feePortion);
				penaltiesPaid = penaltiesPaid.add(penaltyPortion);

				repayment.setPaidAmount(repayment.getPaidAmount().add(remainingAmount));
				repayment.setOutstandingAmount(outstandingForInstallment.subtract(remainingAmount));
				repayment.setStatus(RepaymentStatus.PARTIALLY_PAID);
				repayment.setPaidDate(actualPaymentInstant);

				remainingAmount = BigDecimal.ZERO;
			}

			updatedRepayments.add(repayment);
		}

		// Update loan's repayment schedule
		loan.setRepaymentSchedule(updatedRepayments);

		// Create repayment transaction
		transactionService.createTransaction(
				CreateTransactionRequest.builder().loanId(loan.getId()).type(TransactionType.REPAYMENT).amount(amount)
						.principalPortion(principalPaid).interestPortion(interestPaid).feePortion(feesPaid)
						.penaltyPortion(penaltiesPaid).affectedRepaymentIds(affectedRepaymentIds)
						.transactionDate(Instant.now()).notes("Loan repayment").build());

		// Update loan status and summary
		updateLoanSummary(loan);

		// Get product name
		var product = loanProductConfig.getProductById(loan.getProductId());
		String productName = product != null ? product.getName() : UNKNOWN_PRODUCT;

		return convertToLoanDetailsDto(loan, productName);
	}

	@Override
	@Transactional
	public LoanDetailsDto waiveCharge(UUID loanId, UUID chargeId) {
		Loan loan = getLoanEntityById(loanId);

		// Find charge
		Optional<LoanCharge> chargeOpt = loan.getCharges().stream().filter(c -> c.getId().equals(chargeId)).findFirst();

		if (chargeOpt.isEmpty()) {
			throw new ResourceNotFoundException("Charge not found with ID: " + chargeId);
		}

		LoanCharge charge = chargeOpt.get();

		// Validate charge status
		if (charge.isPaid()) {
			throw new LoanProcessingException("Cannot waive a charge that has already been paid",
					ErrorCode.CHARGE_ALREADY_PAID);
		}

		if (charge.isWaived()) {
			throw new LoanProcessingException("Charge has already been waived", ErrorCode.CHARGE_ALREADY_WAIVED);
		}

		// Create waiver transaction
		transactionService.createTransaction(CreateTransactionRequest.builder().loanId(loan.getId())
				.type(TransactionType.WAIVER).amount(charge.getAmount()).feePortion(charge.getAmount())
				.transactionDate(Instant.now()).notes("Charge waiver").build());

		// Waive charge
		charge.setWaived(true);

		// Update loan summary
		updateLoanSummary(loan);

		// Get product name
		var product = loanProductConfig.getProductById(loan.getProductId());
		String productName = product != null ? product.getName() : UNKNOWN_PRODUCT;

		return convertToLoanDetailsDto(loan, productName);
	}

	@Override
	@Transactional
	public LoanDetailsDto writeOffLoan(UUID loanId, String writeOffReason) {
		Loan loan = getLoanEntityById(loanId);

		// Validate loan status
		if (loan.getStatus() != LoanStatus.ACTIVE) {
			throw new LoanProcessingException("Cannot write off loan with status: " + loan.getStatus(),
					ErrorCode.INVALID_LOAN_STATUS);
		}

		// Create write-off transaction
		transactionService.createTransaction(CreateTransactionRequest.builder().loanId(loan.getId())
				.type(TransactionType.WRITE_OFF).amount(loan.getTotalOutstanding())
				.principalPortion(loan.getOutstandingPrincipal()).interestPortion(loan.getOutstandingInterest())
				.transactionDate(Instant.now()).notes(writeOffReason).build());

		// Update status
		loan.setStatus(LoanStatus.WRITTEN_OFF);
		loan = loanRepository.save(loan);

		// Get product name
		var product = loanProductConfig.getProductById(loan.getProductId());
		String productName = product != null ? product.getName() : UNKNOWN_PRODUCT;

		return convertToLoanDetailsDto(loan, productName);
	}

	@Override
	public List<Repayment> getRepaymentSchedule(UUID loanId) {
		Loan loan = getLoanEntityById(loanId);
		return new ArrayList<>(loan.getRepaymentSchedule());
	}

	@Override
	@Transactional
	public LoanDetailsDto recalculateLoanSchedule(UUID loanId) {
		Loan loan = getLoanEntityById(loanId);

		// Get loan product
		var product = loanProductConfig.getProductById(loan.getProductId());
		if (product == null) {
			throw new ResourceNotFoundException("Loan product not found with ID: " + loan.getProductId());
		}

		// For simplicity, we'll regenerate the entire schedule
		Loan tempLoan = loanFactory.createLoan(LoanApplicationDto.builder().customerId(loan.getCustomerId())
				.productId(loan.getProductId()).principalAmount(loan.getPrincipal()).termInDays(loan.getTermInDays())
				.preferredDisbursementDate(loan.getDisbursementDate()).build(), product);

		// Update loan with new schedule
		loan.setRepaymentSchedule(tempLoan.getRepaymentSchedule());
		updateLoanSummary(loan);

		return convertToLoanDetailsDto(loan, product.getName());
	}

	@Override
	@Transactional
	public LoanDetailsDto closeLoan(UUID loanId) {
		Loan loan = getLoanEntityById(loanId);

		// Validate loan status
		if (loan.getStatus() != LoanStatus.ACTIVE) {
			throw new LoanProcessingException("Cannot close loan with status: " + loan.getStatus(),
					ErrorCode.INVALID_LOAN_STATUS);
		}

		// Check if loan is fully paid
		boolean isFullyPaid = loan.getRepaymentSchedule().stream()
				.allMatch(r -> r.getStatus() == RepaymentStatus.PAID || r.getStatus() == RepaymentStatus.WAIVED);

		if (!isFullyPaid) {
			throw new LoanProcessingException("Cannot close loan that is not fully paid",
					ErrorCode.LOAN_NOT_FULLY_PAID);
		}

		// Update status
		loan.setStatus(LoanStatus.CLOSED);
		loan = loanRepository.save(loan);

		// Get product name
		var product = loanProductConfig.getProductById(loan.getProductId());
		String productName = product != null ? product.getName() : UNKNOWN_PRODUCT;

		return convertToLoanDetailsDto(loan, productName);
	}

	@Override
	public LoanDetailsDto getLoanById(UUID loanId) {
		Loan loan = getLoanEntityById(loanId);

		// Get product name
		var product = loanProductConfig.getProductById(loan.getProductId());
		String productName = product != null ? product.getName() : UNKNOWN_PRODUCT;

		return convertToLoanDetailsDto(loan, productName);
	}

	@Override
	public List<LoanDetailsDto> getLoansByCustomerId(UUID customerId) {
		List<Loan> loans = loanRepository.findByCustomerId(customerId);

		return loans.stream().map(loan -> {
			var product = loanProductConfig.getProductById(loan.getProductId());
			String productName = product != null ? product.getName() : UNKNOWN_PRODUCT;
			return convertToLoanDetailsDto(loan, productName);
		}).toList();
	}

	@Override
	public List<LoanDetailsDto> getLoansByStatus(LoanStatus status) {
		List<Loan> loans = loanRepository.findByStatus(status.name());

		return loans.stream().map(loan -> {
			var product = loanProductConfig.getProductById(loan.getProductId());
			String productName = product != null ? product.getName() : UNKNOWN_PRODUCT;
			return convertToLoanDetailsDto(loan, productName);
		}).toList();
	}

	@Override
	@Transactional
	public LoanDetailsDto rejectLoan(UUID loanId, String rejectionReason) {
		Loan loan = getLoanEntityById(loanId);

		// Validate current status
		if (loan.getStatus() != LoanStatus.PENDING_APPROVAL) {
			throw new LoanProcessingException("Cannot reject loan with status: " + loan.getStatus(),
					ErrorCode.INVALID_LOAN_STATUS);
		}

		// Update status
		loan.setStatus(LoanStatus.REJECTED);
		loan = loanRepository.save(loan);

		// Get product name
		var product = loanProductConfig.getProductById(loan.getProductId());
		String productName = product != null ? product.getName() : UNKNOWN_PRODUCT;

		return convertToLoanDetailsDto(loan, productName);
	}

	// Transaction-related methods - Delegate to LoanTransactionService

	@Override
	public LoanTransactionDto createTransaction(CreateTransactionRequest request) {
		return transactionService.createTransaction(request);
	}

	@Override
	public LoanTransactionDto reverseTransaction(UUID transactionId, String notes) {
		return transactionService.reverseTransaction(transactionId, notes);
	}

	@Override
	public LoanTransactionDto getTransactionById(UUID transactionId) {
		return transactionService.getTransactionById(transactionId);
	}

	@Override
	public List<LoanTransactionDto> getTransactionsByType(UUID loanId, TransactionType type) {
		return transactionService.getTransactionsByType(loanId, type);
	}

	@Override
	public List<LoanTransactionDto> getTransactionsByDateRange(UUID loanId, Instant startDate, Instant endDate) {
		return transactionService.getTransactionsByDateRange(loanId, startDate, endDate);
	}

	@Override
	public List<LoanTransactionDto> getTransactionsByRepaymentId(UUID repaymentId) {
		return transactionService.getTransactionsByRepaymentId(repaymentId);
	}

	@Override
	public TransactionHistoryResponse getTransactionHistory(UUID loanId, TransactionHistoryFilters filters, int page,
			int size) {
		return transactionService.getTransactionHistory(loanId, filters, page, size);
	}

	// Helper methods

	private Loan getLoanEntityById(UUID loanId) {
		if (loanId == null) {
			throw new IllegalArgumentException("Loan ID cannot be null");
		}

		Optional<Loan> loanOpt = loanRepository.findById(loanId);
		if (loanOpt.isEmpty()) {
			throw new ResourceNotFoundException("Loan not found with ID: " + loanId);
		}

		return loanOpt.get();
	}

	private LoanDetailsDto convertToLoanDetailsDto(Loan loan, String productName) {
		LoanDetailsDto dto = loanMapper.toDto(loan);
		dto.setProductName(productName);
		return dto;
	}

	private Set<Repayment> recalculateScheduleDates(Set<Repayment> schedule, Instant newDisbursementDate) {
		Set<Repayment> updatedSchedule = new HashSet<>();

		// Sort by installment number
		List<Repayment> sortedSchedule = schedule.stream().sorted(Comparator.comparing(Repayment::getInstallmentNumber))
				.toList();

		// Update due dates
		LocalDate disbursementLocalDate = LocalDate.ofInstant(newDisbursementDate, ZoneId.systemDefault());
		LocalDate currentDueDate = disbursementLocalDate.plusDays(30);

		for (Repayment repayment : sortedSchedule) {
			Instant dueDateInstant = currentDueDate.atStartOfDay(ZoneId.systemDefault()).toInstant();
			repayment.setDueDate(dueDateInstant);
			currentDueDate = currentDueDate.plusDays(30);
			updatedSchedule.add(repayment);
		}

		return updatedSchedule;
	}

	private void applyDisbursementCharges(final Loan loan) {
		BigDecimal principal = loan.getPrincipal();

		// Find and process disbursement charges
		for (LoanCharge charge : loan.getCharges()) {
			// Use equals method for proper null checking with enums
			if (ChargeTime.DISBURSEMENT.equals(charge.getChargeTime()) && !charge.isPaid() && !charge.isWaived()) {
				// Create context for charge calculation
				ChargeCalculationMethod.LoanChargeCalculationContext context = new ChargeCalculationMethod.LoanChargeCalculationContext.Builder()
						.amount(principal).interest(loan.getOutstandingInterest()).chargeValue(charge.getPercentage())
						.disbursementAmount(principal).amountOverdue(BigDecimal.ZERO).scale(4).build();

				// Calculate charge amount using the charge's calculateAmount method
				BigDecimal calculatedAmount = charge.calculateAmount(context);

				// Update charge amount
				charge.setAmount(calculatedAmount);

				// Apply fee according to the fee application method
				FeeApplicationMethod feeApplicationMethod = charge.getFeeApplicationMethod();
				if (feeApplicationMethod == null) {
					// Default to SEPARATE_PAYMENT if not specified
					feeApplicationMethod = FeeApplicationMethod.SEPARATE_PAYMENT;
					charge.setFeeApplicationMethod(feeApplicationMethod);
				}

				// Get the appropriate strategy and apply the fee
				feeApplicationStrategyFactory.getStrategy(feeApplicationMethod).applyFee(loan, charge);

				// Adjust repayment schedule if needed
				feeApplicationStrategyFactory.getStrategy(feeApplicationMethod).adjustRepaymentSchedule(loan, charge);
			}
		}

		loan.updateBalances();
	}

	private void updateLoanSummary(final Loan loan) {
		Set<Repayment> schedule = loan.getRepaymentSchedule();

		// Calculate outstanding principal and interest
		BigDecimal outstandingPrincipal = BigDecimal.ZERO;
		BigDecimal outstandingInterest = BigDecimal.ZERO;

		for (Repayment repayment : schedule) {
			if (repayment.getStatus() != RepaymentStatus.PAID && repayment.getStatus() != RepaymentStatus.WAIVED) {
				outstandingPrincipal = outstandingPrincipal.add(repayment.getPrincipalAmount()
						.subtract(repayment.getPaidAmount().min(repayment.getPrincipalAmount())));

				BigDecimal paidPrincipal = repayment.getPaidAmount().min(repayment.getPrincipalAmount());
				BigDecimal remainingPaid = repayment.getPaidAmount().subtract(paidPrincipal);

				outstandingInterest = outstandingInterest.add(repayment.getInterestAmount().subtract(remainingPaid));
			}
		}

		// Set loan summary fields
		loan.setOutstandingPrincipal(outstandingPrincipal);
		loan.setOutstandingInterest(outstandingInterest);
		loan.setTotalOutstanding(outstandingPrincipal.add(outstandingInterest));

		// Calculate completed and remaining installments
		long completedInstallments = schedule.stream()
				.filter(r -> r.getStatus() == RepaymentStatus.PAID || r.getStatus() == RepaymentStatus.WAIVED).count();

		loan.setCompletedInstallments((int) completedInstallments);
		loan.setRemainingInstallments(schedule.size() - (int) completedInstallments);

		// Determine next payment due date
		schedule.stream().filter(r -> r.getStatus() != RepaymentStatus.PAID && r.getStatus() != RepaymentStatus.WAIVED)
				.min(Comparator.comparing(Repayment::getDueDate)).ifPresent(r -> {
					LocalDate dueDate = LocalDate.ofInstant(r.getDueDate(), ZoneId.systemDefault());
					loan.setNextPaymentDueDate(dueDate);
				});

		// Check if loan is fully paid
		boolean isFullyPaid = schedule.stream()
				.allMatch(r -> r.getStatus() == RepaymentStatus.PAID || r.getStatus() == RepaymentStatus.WAIVED);

		if (isFullyPaid && loan.getStatus() == LoanStatus.ACTIVE) {
			loan.setStatus(LoanStatus.CLOSED);
		}

		// Save updated loan (this will cascade save all child entities)
		loanRepository.save(loan);
	}
}
