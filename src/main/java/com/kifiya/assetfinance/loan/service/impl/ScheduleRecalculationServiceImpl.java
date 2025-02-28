package com.kifiya.assetfinance.loan.service.impl;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kifiya.assetfinance.common.enums.ErrorCode;
import com.kifiya.assetfinance.loan.enums.RepaymentStatus;
import com.kifiya.assetfinance.loan.exception.LoanProcessingException;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.Repayment;
import com.kifiya.assetfinance.loan.repository.LoanRepository;
import com.kifiya.assetfinance.loan.service.IdempotencyManager;
import com.kifiya.assetfinance.loan.service.RepaymentScheduleGenerator;
import com.kifiya.assetfinance.loan.service.ScheduleRecalculationService;
import com.kifiya.assetfinance.loan.service.TransactionIdGenerator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of the schedule recalculation service
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleRecalculationServiceImpl implements ScheduleRecalculationService {

	private final LoanRepository loanRepository;
	private final List<RepaymentScheduleGenerator> scheduleGenerators;
	private final TransactionIdGenerator transactionIdGenerator;
	private final IdempotencyManager idempotencyManager;

	@Override
	@Transactional
	public boolean recalculateSchedule(UUID loanId, String reason) {
		log.info("Recalculating schedule for loan {} due to: {}", loanId, reason);

		Loan loan = loanRepository.findById(loanId).orElseThrow(
				() -> new LoanProcessingException("Loan not found: " + loanId, ErrorCode.RESOURCE_NOT_FOUND));

		// Generate operation ID for idempotency
		String operationId = transactionIdGenerator.generateScheduleRecalculationId(loanId, 0, reason);

		// Check idempotency
		if (idempotencyManager.isProcessed(operationId)) {
			log.info("Schedule recalculation already processed for loan {}", loanId);
			return true;
		}

		// Determine the adjustment strategy
		String adjustmentStrategy = determineAdjustmentStrategy(loan);

		// Apply the adjustment strategy
		applyAdjustmentStrategy(loan, adjustmentStrategy);

		// Save the loan with updated schedule
		loanRepository.save(loan);

		// Mark as processed
		idempotencyManager.markAsProcessed(operationId);

		log.info("Schedule recalculation completed for loan {}", loanId);
		return true;
	}

	/**
	 * Determine the adjustment strategy for a loan
	 * 
	 * @param loan
	 *            The loan
	 * @return The adjustment strategy
	 */
	private String determineAdjustmentStrategy(Loan loan) {
		// Default to the strategy defined in the loan
		String strategy = loan.getScheduleAdjustmentStrategy();

		// If not defined, use a default strategy
		if (strategy == null || strategy.isEmpty()) {
			strategy = "ADJUST_FINAL_PAYMENT";
		}

		return strategy;
	}

	/**
	 * Apply the adjustment strategy to a loan
	 * 
	 * @param loan
	 *            The loan
	 * @param adjustmentStrategy
	 *            The adjustment strategy
	 */
	private void applyAdjustmentStrategy(Loan loan, String adjustmentStrategy) {
		switch (adjustmentStrategy) {
			case "ADJUST_FINAL_PAYMENT" :
				applyAdjustFinalPaymentStrategy(loan);
				break;
			case "REGENERATE_REMAINING" :
				applyRegenerateRemainingStrategy(loan);
				break;
			case "REGENERATE_ALL" :
				applyRegenerateAllStrategy(loan);
				break;
			default :
				applyAdjustFinalPaymentStrategy(loan);
				break;
		}
	}

	/**
	 * Apply the adjust final payment strategy
	 * 
	 * @param loan
	 *            The loan
	 */
	private void applyAdjustFinalPaymentStrategy(Loan loan) {
		log.info("Applying ADJUST_FINAL_PAYMENT strategy for loan {}", loan.getId());

		// Get the current repayment schedule
		Set<Repayment> currentSchedule = loan.getRepaymentSchedule();
		Set<Repayment> newSchedule = new HashSet<>(currentSchedule);

		// Find the final payment
		Optional<Repayment> finalPaymentOpt = currentSchedule.stream()
				.filter(r -> r.getStatus() == RepaymentStatus.PENDING)
				.max((r1, r2) -> r1.getDueDate().compareTo(r2.getDueDate()));

		if (finalPaymentOpt.isPresent()) {
			Repayment finalPayment = finalPaymentOpt.get();

			// Remove the final payment from the new schedule
			newSchedule.remove(finalPayment);

			// Create a new final payment with adjusted amounts
			Repayment adjustedFinalPayment = finalPayment.toBuilder().id(UUID.randomUUID())
					.principalAmount(loan.getOutstandingPrincipal()).interestAmount(loan.getOutstandingInterest())
					.totalAmount(loan.getTotalOutstanding()).outstandingAmount(loan.getTotalOutstanding()).build();

			// Add the adjusted final payment to the new schedule
			newSchedule.add(adjustedFinalPayment);

			// Update the loan's repayment schedule
			loan.updateRepaymentSchedule(newSchedule);
		}
	}

	/**
	 * Apply the regenerate remaining strategy
	 * 
	 * @param loan
	 *            The loan
	 */
	private void applyRegenerateRemainingStrategy(Loan loan) {
		log.info("Applying REGENERATE_REMAINING strategy for loan {}", loan.getId());

		// Get the current repayment schedule
		Set<Repayment> currentSchedule = loan.getRepaymentSchedule();
		Set<Repayment> newSchedule = new HashSet<>();

		// Keep paid installments
		currentSchedule.stream().filter(r -> r.getStatus() == RepaymentStatus.PAID).forEach(newSchedule::add);

		// Find the appropriate schedule generator
		RepaymentScheduleGenerator generator = findScheduleGenerator(loan);

		// Generate a new schedule for remaining installments
		LocalDate startDate = LocalDate.now();
		if (!newSchedule.isEmpty()) {
			startDate = newSchedule.stream().map(Repayment::getDueDate).max(LocalDate::compareTo).orElse(startDate);
		}

		int remainingInstallments = loan.getRemainingInstallments();
		if (remainingInstallments <= 0) {
			remainingInstallments = 1; // At least one installment
		}

		Set<Repayment> newRepayments = generator.generateRemainingSchedule(loan, startDate, remainingInstallments,
				loan.getOutstandingPrincipal(), loan.getOutstandingInterest());

		// Add the new repayments to the schedule
		newSchedule.addAll(newRepayments);

		// Update the loan's repayment schedule
		loan.updateRepaymentSchedule(newSchedule);
	}

	/**
	 * Apply the regenerate all strategy
	 * 
	 * @param loan
	 *            The loan
	 */
	private void applyRegenerateAllStrategy(Loan loan) {
		log.info("Applying REGENERATE_ALL strategy for loan {}", loan.getId());

		// Find the appropriate schedule generator
		RepaymentScheduleGenerator generator = findScheduleGenerator(loan);

		// Generate a completely new schedule
		Set<Repayment> newRepayments = generator.generateSchedule(loan);

		// Update the loan's repayment schedule
		loan.updateRepaymentSchedule(newRepayments);
	}

	/**
	 * Find the appropriate schedule generator for a loan
	 * 
	 * @param loan
	 *            The loan
	 * @return The schedule generator
	 */
	private RepaymentScheduleGenerator findScheduleGenerator(Loan loan) {
		Optional<RepaymentScheduleGenerator> generator = scheduleGenerators.stream().filter(g -> g.appliesTo(loan))
				.findFirst();

		return generator.orElseThrow(() -> new LoanProcessingException(
				"No schedule generator found for amortization method: " + loan.getAmortizationMethod(),
				ErrorCode.UNSUPPORTED_CALCULATION_METHOD));
	}
}
