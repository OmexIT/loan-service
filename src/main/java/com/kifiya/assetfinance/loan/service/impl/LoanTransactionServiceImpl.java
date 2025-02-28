package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kifiya.assetfinance.common.enums.ErrorCode;
import com.kifiya.assetfinance.common.exception.ResourceNotFoundException;
import com.kifiya.assetfinance.loan.dto.transaction.CreateTransactionRequest;
import com.kifiya.assetfinance.loan.dto.transaction.LoanTransactionDto;
import com.kifiya.assetfinance.loan.dto.transaction.TransactionHistoryFilters;
import com.kifiya.assetfinance.loan.dto.transaction.TransactionHistoryResponse;
import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.enums.TransactionType;
import com.kifiya.assetfinance.loan.exception.LoanProcessingException;
import com.kifiya.assetfinance.loan.mapper.LoanTransactionMapper;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.model.LoanTransaction;
import com.kifiya.assetfinance.loan.model.Repayment;
import com.kifiya.assetfinance.loan.repository.LoanRepository;
import com.kifiya.assetfinance.loan.service.IdempotencyManager;
import com.kifiya.assetfinance.loan.service.LoanTransactionService;
import com.kifiya.assetfinance.loan.service.PaymentAllocationStrategy;
import com.kifiya.assetfinance.loan.service.ScheduleSynchronizationService;
import com.kifiya.assetfinance.loan.service.TransactionIdGenerator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of the loan transaction service
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoanTransactionServiceImpl implements LoanTransactionService {

	private final LoanRepository loanRepository;
	private final LoanTransactionMapper transactionMapper;
	private final List<PaymentAllocationStrategy> allocationStrategies;
	private final ScheduleSynchronizationService scheduleSynchronizationService;
	private final IdempotencyManager idempotencyManager;
	private final TransactionIdGenerator transactionIdGenerator;

	@Override
	@Transactional
	public LoanTransactionDto createTransaction(CreateTransactionRequest request) {
		validateTransaction(request);

		// Generate idempotency key if not provided
		String idempotencyKey = request.getIdempotencyKey();
		if (idempotencyKey == null || idempotencyKey.isEmpty()) {
			idempotencyKey = transactionIdGenerator.generateTransactionId(request.getLoanId(), request.getType(),
					request.getAmount());
		}

		// Execute with idempotency
		return idempotencyManager.executeIdempotently(idempotencyKey, () -> {
			Loan loan = getLoanById(request.getLoanId());

			// Create transaction
			LoanTransaction transaction = LoanTransaction.builder().id(UUID.randomUUID()).loanId(request.getLoanId())
					.type(request.getType())
					.transactionDate(
							request.getTransactionDate() != null ? request.getTransactionDate() : Instant.now())
					.amount(request.getAmount()).principalPortion(request.getPrincipalPortion())
					.interestPortion(request.getInterestPortion()).feePortion(request.getFeePortion())
					.penaltyPortion(request.getPenaltyPortion()).notes(request.getNotes()).createdAt(Instant.now())
					.createdBy("SYSTEM") // TODO: get from security context
					.build();

			// Initialize transaction with default values
			transaction.initialize();

			// If payment components are not specified, allocate based on strategy
			if (transaction.getType() == TransactionType.REPAYMENT && !transaction.validateAmountComponents()) {
				allocatePayment(loan, transaction);
			}

			// Update running balances
			updateTransactionBalances(loan, transaction);

			// Synchronize with payment schedule
			Set<Repayment> affectedRepayments = scheduleSynchronizationService.synchronizeSchedule(loan, transaction);

			// Set affected repayments on transaction
			if (!affectedRepayments.isEmpty()) {
				transaction.setAffectedRepaymentIds(
						affectedRepayments.stream().map(Repayment::getId).collect(Collectors.toSet()));
			}

			// Add transaction to loan aggregate
			loan.addTransaction(transaction);

			// Update loan balances
			loan.updateBalances();

			// Save loan with transaction
			loan = loanRepository.save(loan);

			// Find the saved transaction
			LoanTransaction savedTransaction = loan.getTransactions().stream()
					.filter(t -> t.getId().equals(transaction.getId())).findFirst()
					.orElseThrow(() -> new LoanProcessingException("Failed to save transaction",
							ErrorCode.TRANSACTION_SAVE_FAILED));

			log.info("Created transaction {} of type {} for loan {} with amount {}", savedTransaction.getId(),
					savedTransaction.getType(), loan.getId(), savedTransaction.getAmount());

			return transactionMapper.toDto(savedTransaction);
		});
	}

	@Override
	@Transactional
	public LoanTransactionDto reverseTransaction(UUID transactionId, String notes) {
		// Generate idempotency key
		String idempotencyKey = "reversal_" + transactionId;

		// Execute with idempotency
		return idempotencyManager.executeIdempotently(idempotencyKey, () -> {
			// Find loan with transaction
			Loan loan = loanRepository.findWithLatestTransaction(transactionId).orElseThrow(
					() -> new ResourceNotFoundException("Transaction not found with ID: " + transactionId));

			// Find original transaction
			LoanTransaction originalTx = loan.getTransactions().stream().filter(t -> t.getId().equals(transactionId))
					.findFirst().orElseThrow(
							() -> new ResourceNotFoundException("Transaction not found with ID: " + transactionId));

			// Validate transaction
			if (originalTx.isReversed()) {
				throw new LoanProcessingException("Transaction has already been reversed", ErrorCode.ALREADY_REVERSED);
			}

			// Create reversal transaction
			LoanTransaction reversalTx = LoanTransaction.builder().id(UUID.randomUUID()).loanId(loan.getId())
					.type(TransactionType.REVERSAL).transactionDate(Instant.now()).amount(originalTx.getAmount())
					.principalPortion(originalTx.getPrincipalPortion()).interestPortion(originalTx.getInterestPortion())
					.feePortion(originalTx.getFeePortion()).penaltyPortion(originalTx.getPenaltyPortion()).notes(notes)
					.createdAt(Instant.now()).createdBy("SYSTEM") // In a real system, get from security context
					.build();

			// Initialize transaction with default values
			reversalTx.initialize();

			// Update running balances
			updateTransactionBalances(loan, reversalTx);

			// Mark original transaction as reversed
			originalTx.setReversed(true);
			originalTx.setReversalTransactionId(reversalTx.getId());
			originalTx.setLastModifiedAt(Instant.now());
			originalTx.setLastModifiedBy("SYSTEM"); // In a real system, get from security context

			// Restore payment schedule
			scheduleSynchronizationService.restoreSchedule(loan, reversalTx, originalTx);

			// Add reversal transaction to loan aggregate
			loan.addTransaction(reversalTx);

			// Update loan balances
			loan.updateBalances();

			// Save loan with transaction
			loan = loanRepository.save(loan);

			// Find the saved reversal transaction
			LoanTransaction savedReversalTx = loan.getTransactions().stream()
					.filter(t -> t.getId().equals(reversalTx.getId())).findFirst()
					.orElseThrow(() -> new LoanProcessingException("Failed to save reversal transaction",
							ErrorCode.TRANSACTION_SAVE_FAILED));

			log.info("Reversed transaction {} with reversal transaction {}", originalTx.getId(),
					savedReversalTx.getId());

			return transactionMapper.toDto(savedReversalTx);
		});
	}

	@Override
	public LoanTransactionDto getTransactionById(UUID transactionId) {
		Loan loan = loanRepository.findWithLatestTransaction(transactionId)
				.orElseThrow(() -> new ResourceNotFoundException("Transaction not found with ID: " + transactionId));

		LoanTransaction transaction = loan.getTransactions().stream().filter(t -> t.getId().equals(transactionId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException("Transaction not found with ID: " + transactionId));

		return transactionMapper.toDto(transaction);
	}

	@Override
	public List<LoanTransactionDto> getTransactionsByType(UUID loanId, TransactionType type) {
		Loan loan = getLoanById(loanId);
		return loan.getTransactions().stream().filter(t -> t.getType() == type).map(transactionMapper::toDto)
				.collect(Collectors.toList());
	}

	@Override
	public List<LoanTransactionDto> getTransactionsByDateRange(UUID loanId, Instant startDate, Instant endDate) {

		return loanRepository.findByIdAndTransactionDateBetween(loanId, startDate, endDate).map(Loan::getTransactions)
				.map(transactions -> transactions.stream().map(transactionMapper::toDto).toList())
				.orElse(Collections.emptyList());
	}

	@Override
	public List<LoanTransactionDto> getTransactionsByRepaymentId(UUID repaymentId) {
		List<Loan> loans = loanRepository.findByAffectedRepaymentId(repaymentId);
		return loans.stream().flatMap(l -> l.getTransactions().stream())
				.filter(t -> t.getAffectedRepaymentIds().contains(repaymentId)).map(transactionMapper::toDto)
				.collect(Collectors.toList());
	}

	@Override
	public TransactionHistoryResponse getTransactionHistory(UUID loanId, TransactionHistoryFilters filters, int page,
			int size) {
		Loan loan = getLoanById(loanId);

		// Filter and sort transactions
		List<LoanTransaction> transactions = loan.getTransactions().stream().filter(t -> {
			if (filters.getStartDate() != null && filters.getEndDate() != null) {
				return t.getTransactionDate().isAfter(filters.getStartDate())
						&& t.getTransactionDate().isBefore(filters.getEndDate());
			}
			return true;
		}).sorted((t1, t2) -> {
			int direction = filters.getSortDirection().equalsIgnoreCase("asc") ? 1 : -1;
			return switch (filters.getSortField()) {
				case "transactionDate" -> direction * t1.getTransactionDate().compareTo(t2.getTransactionDate());
				case "amount" -> direction * t1.getAmount().compareTo(t2.getAmount());
				default -> direction * t1.getTransactionDate().compareTo(t2.getTransactionDate());
			};
		}).collect(Collectors.toList());

		// Paginate
		int start = page * size;
		int end = Math.min(start + size, transactions.size());
		List<LoanTransaction> pageContent = transactions.subList(start, end);

		// Calculate transaction summary
		TransactionHistoryResponse.TransactionSummary summary = calculateTransactionSummary(loan);

		// Build response
		return TransactionHistoryResponse.builder()
				.transactions(pageContent.stream().map(transactionMapper::toDto).collect(Collectors.toList()))
				.pageNumber(page).pageSize(size).totalElements((long) transactions.size())
				.totalPages((int) Math.ceil((double) transactions.size() / size)).hasNext(end < transactions.size())
				.hasPrevious(page > 0).filters(filters).summary(summary).build();
	}

	@Override
	@Transactional
	public void updateTransactionBalances(UUID transactionId) {
		Loan loan = loanRepository.findWithLatestTransaction(transactionId)
				.orElseThrow(() -> new ResourceNotFoundException("Transaction not found with ID: " + transactionId));

		LoanTransaction transaction = loan.getTransactions().stream().filter(t -> t.getId().equals(transactionId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException("Transaction not found with ID: " + transactionId));

		updateTransactionBalances(loan, transaction);
		loanRepository.save(loan);
	}

	@Override
	public void validateTransaction(CreateTransactionRequest request) {
		if (request.getLoanId() == null) {
			throw new IllegalArgumentException("Loan ID is required");
		}

		if (request.getType() == null) {
			throw new IllegalArgumentException("Transaction type is required");
		}

		if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
			throw new IllegalArgumentException("Transaction amount must be positive");
		}

		Loan loan = getLoanById(request.getLoanId());

		if (loan.getStatus() != LoanStatus.ACTIVE) {
			throw new LoanProcessingException("Cannot create transaction for loan with status: " + loan.getStatus(),
					ErrorCode.INVALID_LOAN_STATUS);
		}

		// Validate amount components
		BigDecimal totalComponents = BigDecimal.ZERO;
		if (request.getPrincipalPortion() != null) {
			totalComponents = totalComponents.add(request.getPrincipalPortion());
		}
		if (request.getInterestPortion() != null) {
			totalComponents = totalComponents.add(request.getInterestPortion());
		}
		if (request.getFeePortion() != null) {
			totalComponents = totalComponents.add(request.getFeePortion());
		}
		if (request.getPenaltyPortion() != null) {
			totalComponents = totalComponents.add(request.getPenaltyPortion());
		}

		if (totalComponents.compareTo(request.getAmount()) != 0) {
			throw new LoanProcessingException("Sum of transaction components must equal total amount",
					ErrorCode.INVALID_AMOUNT_COMPONENTS);
		}
	}

	/**
	 * Allocates a payment to different components based on the loan's allocation
	 * strategy
	 * 
	 * @param loan
	 *            The loan
	 * @param transaction
	 *            The transaction
	 */
	private void allocatePayment(Loan loan, LoanTransaction transaction) {
		// Find the appropriate allocation strategy
		PaymentAllocationStrategy strategy = allocationStrategies.stream().filter(s -> s.appliesTo(loan)).findFirst()
				.orElseThrow(() -> new LoanProcessingException(
						"No payment allocation strategy found for loan: " + loan.getId(),
						ErrorCode.UNSUPPORTED_CALCULATION_METHOD));

		// Allocate payment
		PaymentAllocationStrategy.TransactionAllocation allocation = strategy.allocatePayment(loan, null,
				transaction.getAmount());

		// Set allocation components on transaction
		transaction.setPrincipalPortion(allocation.getPrincipalPortion());
		transaction.setInterestPortion(allocation.getInterestPortion());
		transaction.setFeePortion(allocation.getFeePortion());
		transaction.setPenaltyPortion(allocation.getPenaltyPortion());
	}

	/**
	 * Updates the running balances for a transaction
	 * 
	 * @param loan
	 *            The loan
	 * @param transaction
	 *            The transaction
	 */
	private void updateTransactionBalances(Loan loan, LoanTransaction transaction) {
		// Get latest transaction for running balances
		Optional<LoanTransaction> lastTx = loan.getTransactions().stream().filter(tx -> !tx.isReversed())
				.max(Comparator.comparing(LoanTransaction::getTransactionDate));

		BigDecimal outstandingPrincipal = lastTx.map(LoanTransaction::getOutstandingPrincipal)
				.orElse(loan.getOutstandingPrincipal());
		BigDecimal outstandingInterest = lastTx.map(LoanTransaction::getOutstandingInterest)
				.orElse(loan.getOutstandingInterest());
		BigDecimal outstandingFees = lastTx.map(LoanTransaction::getOutstandingFees).orElse(loan.getOutstandingFees());
		BigDecimal outstandingPenalties = lastTx.map(LoanTransaction::getOutstandingPenalties)
				.orElse(loan.getOutstandingPenalties());

		// Update balances based on transaction type
		if (transaction.isCredit()) {
			outstandingPrincipal = outstandingPrincipal.add(transaction.getPrincipalPortion());
			outstandingInterest = outstandingInterest.add(transaction.getInterestPortion());
			outstandingFees = outstandingFees.add(transaction.getFeePortion());
			outstandingPenalties = outstandingPenalties.add(transaction.getPenaltyPortion());
		} else if (transaction.isDebit()) {
			outstandingPrincipal = outstandingPrincipal.subtract(transaction.getPrincipalPortion());
			outstandingInterest = outstandingInterest.subtract(transaction.getInterestPortion());
			outstandingFees = outstandingFees.subtract(transaction.getFeePortion());
			outstandingPenalties = outstandingPenalties.subtract(transaction.getPenaltyPortion());
		}

		// Set running balances
		transaction.setOutstandingPrincipal(outstandingPrincipal);
		transaction.setOutstandingInterest(outstandingInterest);
		transaction.setOutstandingFees(outstandingFees);
		transaction.setOutstandingPenalties(outstandingPenalties);
	}

	private TransactionHistoryResponse.TransactionSummary calculateTransactionSummary(Loan loan) {
		TransactionHistoryResponse.TransactionSummary summary = new TransactionHistoryResponse.TransactionSummary();

		for (LoanTransaction tx : loan.getTransactions()) {
			if (tx.isReversed()) {
				continue;
			}
			switch (tx.getType()) {
				case DISBURSEMENT :
					summary.setTotalDisbursed(summary.getTotalDisbursed().add(tx.getAmount()));
					break;
				case REPAYMENT :
					summary.setTotalRepaid(summary.getTotalRepaid().add(tx.getAmount()));
					summary.setTotalPrincipalRepaid(summary.getTotalPrincipalRepaid().add(tx.getPrincipalPortion()));
					summary.setTotalInterestRepaid(summary.getTotalInterestRepaid().add(tx.getInterestPortion()));
					summary.setTotalFeesRepaid(summary.getTotalFeesRepaid().add(tx.getFeePortion()));
					summary.setTotalPenaltiesRepaid(summary.getTotalPenaltiesRepaid().add(tx.getPenaltyPortion()));
					break;
				case WAIVER :
					summary.setTotalWaived(summary.getTotalWaived().add(tx.getAmount()));
					break;
				case WRITE_OFF :
					summary.setTotalWrittenOff(summary.getTotalWrittenOff().add(tx.getAmount()));
					break;
				case REVERSAL :
					summary.setTotalReversed(summary.getTotalReversed().add(tx.getAmount()));
					break;
				default :
					break;
			}
		}

		return summary;
	}

	private Loan getLoanById(UUID loanId) {
		return loanRepository.findById(loanId)
				.orElseThrow(() -> new ResourceNotFoundException("Loan not found with ID: " + loanId));
	}
}
