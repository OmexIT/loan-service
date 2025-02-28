package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.chrono.ChronoLocalDate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kifiya.assetfinance.loan.enums.RepaymentStatus;
import com.kifiya.assetfinance.loan.enums.TransactionType;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanTransaction;
import com.kifiya.assetfinance.loan.model.Repayment;
import com.kifiya.assetfinance.loan.service.PaymentAllocationStrategy;
import com.kifiya.assetfinance.loan.service.ScheduleRecalculationService;
import com.kifiya.assetfinance.loan.service.ScheduleSynchronizationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of the schedule synchronization service
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleSynchronizationServiceImpl implements ScheduleSynchronizationService {

	private final List<PaymentAllocationStrategy> allocationStrategies;
	private final ScheduleRecalculationService scheduleRecalculationService;

	@Override
	@Transactional
	public Set<Repayment> synchronizeSchedule(Loan loan, LoanTransaction transaction) {
		if (transaction == null) {
			throw new IllegalArgumentException("Transaction cannot be null");
		}

		Set<Repayment> affectedRepayments = new HashSet<>();

		// Process based on transaction type
		switch (transaction.getType()) {
			case REPAYMENT :
				affectedRepayments = processRepaymentTransaction(loan, transaction);
				break;
			case DISBURSEMENT :
				// Disbursements don't directly affect repayment schedule
				break;
			case INTEREST_ACCRUAL :
				// Interest accrual may require schedule recalculation
				loan.setNeedsScheduleEvaluation(true);
				break;
			case WAIVER :
				// Waivers may affect outstanding amounts
				affectedRepayments = processWaiverTransaction(loan, transaction);
				break;
			case WRITE_OFF :
				// Write-offs typically close the loan
				processWriteOffTransaction(loan, transaction);
				break;
			case REVERSAL :
				// Reversals are handled separately
				break;
			default :
				log.warn("Unhandled transaction type: {}", transaction.getType());
				break;
		}

		// Update loan balances
		loan.updateBalances();

		// Evaluate if schedule recalculation is needed
		if (evaluateScheduleRecalculation(loan)) {
			scheduleRecalculationService.recalculateSchedule(loan.getId(),
					"Transaction applied: " + transaction.getId());
		}

		return affectedRepayments;
	}

	@Override
	@Transactional
	public Set<Repayment> restoreSchedule(Loan loan, LoanTransaction reversalTransaction,
			LoanTransaction originalTransaction) {
		if (reversalTransaction == null || originalTransaction == null) {
			throw new IllegalArgumentException("Transactions cannot be null");
		}

		Set<Repayment> affectedRepayments = new HashSet<>();

		// Get the repayments affected by the original transaction
		Set<UUID> originalRepaymentIds = originalTransaction.getAffectedRepaymentIds();
		Set<Repayment> originalRepayments = loan.getRepaymentSchedule().stream()
				.filter(r -> originalRepaymentIds.contains(r.getId())).collect(Collectors.toSet());

		// Process based on original transaction type
		switch (originalTransaction.getType()) {
			case REPAYMENT :
				affectedRepayments = restoreRepaymentTransaction(loan, originalTransaction, originalRepayments);
				break;
			case WAIVER :
				affectedRepayments = restoreWaiverTransaction(loan, originalTransaction, originalRepayments);
				break;
			case WRITE_OFF :
				restoreWriteOffTransaction(loan, originalTransaction);
				break;
			default :
				log.warn("Unhandled reversal for transaction type: {}", originalTransaction.getType());
				break;
		}

		// Update loan balances
		loan.updateBalances();

		// Set the affected repayments on the reversal transaction
		reversalTransaction
				.setAffectedRepaymentIds(affectedRepayments.stream().map(Repayment::getId).collect(Collectors.toSet()));

		// Evaluate if schedule recalculation is needed
		if (evaluateScheduleRecalculation(loan)) {
			scheduleRecalculationService.recalculateSchedule(loan.getId(),
					"Transaction reversed: " + originalTransaction.getId());
		}

		return affectedRepayments;
	}

	@Override
	public Set<Repayment> determineAffectedRepayments(Loan loan, LoanTransaction transaction) {
		if (transaction.getType() != TransactionType.REPAYMENT) {
			return new HashSet<>();
		}

		BigDecimal paymentAmount = transaction.getAmount();
		Set<Repayment> affectedRepayments = new HashSet<>();

		// Get pending repayments sorted by due date
		List<Repayment> pendingRepayments = loan.getRepaymentSchedule().stream()
				.filter(r -> r.getStatus() == RepaymentStatus.PENDING || r.getStatus() == RepaymentStatus.PARTIALLY_PAID
						|| r.getStatus() == RepaymentStatus.OVERDUE)
				.sorted(Comparator.comparing(Repayment::getDueDate)).collect(Collectors.toList());

		BigDecimal remainingAmount = paymentAmount;

		// Allocate payment to repayments
		for (Repayment repayment : pendingRepayments) {
			if (remainingAmount.compareTo(BigDecimal.ZERO) <= 0) {
				break;
			}

			// Get the appropriate allocation strategy
			PaymentAllocationStrategy strategy = findAllocationStrategy(loan);

			// Allocate payment to this repayment
			PaymentAllocationStrategy.TransactionAllocation allocation = strategy.allocatePayment(loan, repayment,
					remainingAmount);

			// Apply payment to repayment
			BigDecimal appliedAmount = repayment.applyPayment(allocation.getTotalAllocated(),
					LocalDate.from(transaction.getTransactionDate()), allocation.getPrincipalPortion(),
					allocation.getInterestPortion(), allocation.getFeePortion(), allocation.getPenaltyPortion());

			// Add to affected repayments
			affectedRepayments.add(repayment);

			// Update remaining amount
			remainingAmount = remainingAmount.subtract(appliedAmount);
		}

		// Handle overpayment if any
		if (remainingAmount.compareTo(BigDecimal.ZERO) > 0) {
			Set<Repayment> overpaymentRepayments = handleOverpayment(loan, transaction);
			affectedRepayments.addAll(overpaymentRepayments);
		}

		return affectedRepayments;
	}

	@Override
	public void updateRepaymentStatus(Loan loan, Set<Repayment> repayments) {
		for (Repayment repayment : repayments) {
			repayment.updatePaymentStatus();
		}
	}

	@Override
	public Set<Repayment> handleOverpayment(Loan loan, LoanTransaction transaction) {
		// Default implementation: apply overpayment to future installments
		// This can be customized based on product rules

		// Get the payment amount
		BigDecimal paymentAmount = transaction.getAmount();

		// Get the total applied to existing repayments
		BigDecimal appliedAmount = BigDecimal.ZERO;
		for (UUID repaymentId : transaction.getAffectedRepaymentIds()) {
			Repayment repayment = loan.getRepaymentSchedule().stream().filter(r -> r.getId().equals(repaymentId))
					.findFirst().orElse(null);

			if (repayment != null) {
				appliedAmount = appliedAmount.add(repayment.getPaidAmount());
			}
		}

		// Calculate overpayment
		BigDecimal overpayment = paymentAmount.subtract(appliedAmount);

		if (overpayment.compareTo(BigDecimal.ZERO) <= 0) {
			return new HashSet<>();
		}

		// Get future repayments sorted by due date
		List<Repayment> futureRepayments = loan.getRepaymentSchedule().stream()
				.filter(r -> r.getStatus() == RepaymentStatus.PENDING
						&& r.getDueDate().isAfter(ChronoLocalDate.from(transaction.getTransactionDate())))
				.sorted(Comparator.comparing(Repayment::getDueDate)).toList();

		Set<Repayment> affectedRepayments = new HashSet<>();
		BigDecimal remainingOverpayment = overpayment;

		// Apply overpayment to future repayments
		for (Repayment repayment : futureRepayments) {
			if (remainingOverpayment.compareTo(BigDecimal.ZERO) <= 0) {
				break;
			}

			// Get the appropriate allocation strategy
			PaymentAllocationStrategy strategy = findAllocationStrategy(loan);

			// Allocate payment to this repayment
			PaymentAllocationStrategy.TransactionAllocation allocation = strategy.allocatePayment(loan, repayment,
					remainingOverpayment);

			// Apply payment to repayment
			BigDecimal appliedOverpayment = repayment.applyPayment(allocation.getTotalAllocated(),
					LocalDate.from(transaction.getTransactionDate()), allocation.getPrincipalPortion(),
					allocation.getInterestPortion(), allocation.getFeePortion(), allocation.getPenaltyPortion());

			// Add to affected repayments
			affectedRepayments.add(repayment);

			// Update remaining overpayment
			remainingOverpayment = remainingOverpayment.subtract(appliedOverpayment);
		}

		// If there's still overpayment, reduce the principal
		if (remainingOverpayment.compareTo(BigDecimal.ZERO) > 0) {
			loan.setOutstandingPrincipal(loan.getOutstandingPrincipal().subtract(remainingOverpayment));
			loan.setNeedsScheduleEvaluation(true);
		}

		return affectedRepayments;
	}

	@Override
	public boolean evaluateScheduleRecalculation(Loan loan) {
		// Evaluate if schedule recalculation is needed based on various factors

		// 1. If explicitly marked for evaluation
		if (loan.isNeedsScheduleEvaluation()) {
			return true;
		}

		// 2. If there are significant overpayments
		BigDecimal totalPaid = BigDecimal.ZERO;
		BigDecimal totalDue = BigDecimal.ZERO;

		for (Repayment repayment : loan.getRepaymentSchedule()) {
			if (repayment.getStatus() == RepaymentStatus.PAID
					|| repayment.getStatus() == RepaymentStatus.PARTIALLY_PAID) {
				totalPaid = totalPaid.add(repayment.getPaidAmount());
			}
			totalDue = totalDue.add(repayment.getTotalAmount());
		}

		// If paid amount exceeds due amount by more than 10%, recalculate
		if (totalPaid.compareTo(totalDue.multiply(new BigDecimal("1.1"))) > 0) {
			return true;
		}

		// 3. If there are significant changes in interest rates or other loan terms
		// This would be implemented based on business rules

		return false;
	}

	// Helper methods

	private Set<Repayment> processRepaymentTransaction(Loan loan, LoanTransaction transaction) {
		// Determine affected repayments
		Set<Repayment> affectedRepayments = determineAffectedRepayments(loan, transaction);

		// Update repayment status
		updateRepaymentStatus(loan, affectedRepayments);

		// Set affected repayments on transaction
		transaction
				.setAffectedRepaymentIds(affectedRepayments.stream().map(Repayment::getId).collect(Collectors.toSet()));

		return affectedRepayments;
	}

	private Set<Repayment> processWaiverTransaction(Loan loan, LoanTransaction transaction) {
		// Implementation depends on business rules for waivers
		// For example, waiving interest on specific installments

		// For now, just mark the loan for schedule evaluation
		loan.setNeedsScheduleEvaluation(true);

		return new HashSet<>();
	}

	private void processWriteOffTransaction(Loan loan, LoanTransaction transaction) {
		// Implementation depends on business rules for write-offs
		// Typically, this would close the loan and mark all installments as paid

		// For now, just mark all pending repayments as waived
		loan.getRepaymentSchedule().stream().filter(r -> r.getStatus() == RepaymentStatus.PENDING
				|| r.getStatus() == RepaymentStatus.PARTIALLY_PAID || r.getStatus() == RepaymentStatus.OVERDUE)
				.forEach(r -> r.setStatus(RepaymentStatus.WAIVED));
	}

	private Set<Repayment> restoreRepaymentTransaction(Loan loan, LoanTransaction originalTransaction,
			Set<Repayment> originalRepayments) {
		// Restore the original state of the repayments
		// This is a simplified implementation and would need to be enhanced based on
		// business rules

		for (Repayment repayment : originalRepayments) {
			// Reset paid amounts
			repayment.setPaidAmount(BigDecimal.ZERO);
			repayment.setPrincipalPaid(BigDecimal.ZERO);
			repayment.setInterestPaid(BigDecimal.ZERO);
			repayment.setFeesPaid(BigDecimal.ZERO);
			repayment.setPenaltiesPaid(BigDecimal.ZERO);
			repayment.setPaidDate(null);

			// Update status
			repayment.updatePaymentStatus();
		}

		return originalRepayments;
	}

	private Set<Repayment> restoreWaiverTransaction(Loan loan, LoanTransaction originalTransaction,
			Set<Repayment> originalRepayments) {
		// Implementation depends on business rules for waiver reversals

		// For now, just mark the loan for schedule evaluation
		loan.setNeedsScheduleEvaluation(true);

		return originalRepayments;
	}

	private void restoreWriteOffTransaction(Loan loan, LoanTransaction originalTransaction) {
		// Implementation depends on business rules for write-off reversals

		// For now, just mark the loan for schedule evaluation
		loan.setNeedsScheduleEvaluation(true);
	}

	private PaymentAllocationStrategy findAllocationStrategy(Loan loan) {
		return allocationStrategies.stream().filter(strategy -> strategy.appliesTo(loan)).findFirst().orElseThrow(
				() -> new IllegalStateException("No payment allocation strategy found for loan: " + loan.getId()));
	}
}
