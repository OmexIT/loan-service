package com.kifiya.assetfinance.loan.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kifiya.assetfinance.common.enums.ErrorCode;
import com.kifiya.assetfinance.loan.dto.transaction.CreateTransactionRequest;
import com.kifiya.assetfinance.loan.enums.TransactionType;
import com.kifiya.assetfinance.loan.exception.LoanProcessingException;
import com.kifiya.assetfinance.loan.model.InterestCalculationRecord;
import com.kifiya.assetfinance.loan.model.Loan;
import com.kifiya.assetfinance.loan.repository.InterestCalculationRecordRepository;
import com.kifiya.assetfinance.loan.repository.LoanRepository;
import com.kifiya.assetfinance.loan.service.IdempotencyManager;
import com.kifiya.assetfinance.loan.service.InterestCalculationService;
import com.kifiya.assetfinance.loan.service.InterestCalculationStrategy;
import com.kifiya.assetfinance.loan.service.LoanTransactionService;
import com.kifiya.assetfinance.loan.service.TransactionIdGenerator;

import lombok.extern.slf4j.Slf4j;

/**
 * Implementation of the interest calculation service
 */
@Slf4j
@Service
public class InterestCalculationServiceImpl implements InterestCalculationService {

	private final LoanRepository loanRepository;
	private final InterestCalculationRecordRepository calculationRepository;
	private final LoanTransactionService transactionService;
	private final TransactionIdGenerator transactionIdGenerator;
	private final IdempotencyManager idempotencyManager;
	private final Map<String, InterestCalculationStrategy> calculationStrategies;

	@Autowired
	public InterestCalculationServiceImpl(LoanRepository loanRepository,
			InterestCalculationRecordRepository calculationRepository, LoanTransactionService transactionService,
			TransactionIdGenerator transactionIdGenerator, IdempotencyManager idempotencyManager,
			List<InterestCalculationStrategy> strategies) {
		this.loanRepository = loanRepository;
		this.calculationRepository = calculationRepository;
		this.transactionService = transactionService;
		this.transactionIdGenerator = transactionIdGenerator;
		this.idempotencyManager = idempotencyManager;

		// Map strategies by their calculation method
		this.calculationStrategies = new HashMap<>();
		strategies.forEach(strategy -> this.calculationStrategies.put(strategy.getCalculationMethod(), strategy));
	}

	@Override
	@Transactional
	public InterestCalculationRecord calculateInterest(UUID loanId, LocalDate calculationDate) {
		Loan loan = loanRepository.findById(loanId).orElseThrow(
				() -> new LoanProcessingException("Loan not found: " + loanId, ErrorCode.RESOURCE_NOT_FOUND));

		// Determine the period for interest calculation
		LocalDate fromDate = loan.getLastInterestCalculationDate() != null
				? loan.getLastInterestCalculationDate()
				: loan.getDisbursementDate();

		return calculateInterestForPeriod(loanId, fromDate, calculationDate, calculationDate);
	}

	@Override
	@Transactional
	public InterestCalculationRecord calculateInterestForPeriod(UUID loanId, LocalDate fromDate, LocalDate toDate,
			LocalDate calculationDate) {

		Loan loan = loanRepository.findById(loanId).orElseThrow(
				() -> new LoanProcessingException("Loan not found: " + loanId, ErrorCode.RESOURCE_NOT_FOUND));

		// Check if calculation already exists for this period
		Optional<InterestCalculationRecord> existingCalculation = calculationRepository
				.findByLoanIdAndCalculationDateBetween(loanId, fromDate, toDate).stream().findFirst();

		if (existingCalculation.isPresent()) {
			log.info("Interest calculation already exists for loan {} for period {} to {}", loanId, fromDate, toDate);
			return existingCalculation.get();
		}

		// Get the appropriate calculation strategy
		String calculationMethod = loan.getInterestCalculationMethod();
		InterestCalculationStrategy strategy = calculationStrategies.get(calculationMethod);

		if (strategy == null) {
			throw new LoanProcessingException("Unsupported interest calculation method: " + calculationMethod,
					ErrorCode.UNSUPPORTED_CALCULATION_METHOD);
		}

		// Calculate interest
		InterestCalculationRecord calculationRecord = strategy.calculateInterest(loanId, loan.getOutstandingPrincipal(),
				loan.getInterestRate(), fromDate, toDate, calculationDate);

		// Save the calculation record
		calculationRecord = calculationRepository.save(calculationRecord);

		// Update the loan's last interest calculation date
		loan.setLastInterestCalculationDate(toDate);
		loan.setNeedsScheduleEvaluation(true);
		loanRepository.save(loan);

		log.info("Interest calculated for loan {}: {} for period {} to {}", loanId,
				calculationRecord.getInterestAmount(), fromDate, toDate);

		return calculationRecord;
	}

	@Override
	public BigDecimal previewInterestAmount(UUID loanId, LocalDate calculationDate) {
		Loan loan = loanRepository.findById(loanId).orElseThrow(
				() -> new LoanProcessingException("Loan not found: " + loanId, ErrorCode.RESOURCE_NOT_FOUND));

		// Determine the period for interest calculation
		LocalDate fromDate = loan.getLastInterestCalculationDate() != null
				? loan.getLastInterestCalculationDate()
				: loan.getDisbursementDate();

		// Get the appropriate calculation strategy
		String calculationMethod = loan.getInterestCalculationMethod();
		InterestCalculationStrategy strategy = calculationStrategies.get(calculationMethod);

		if (strategy == null) {
			throw new LoanProcessingException("Unsupported interest calculation method: " + calculationMethod,
					ErrorCode.UNSUPPORTED_CALCULATION_METHOD);
		}

		// Preview interest amount
		return strategy.previewInterestAmount(loan.getOutstandingPrincipal(), loan.getInterestRate(), fromDate,
				calculationDate);
	}

	@Override
	@Transactional
	public UUID postInterestCalculation(UUID calculationId) {
		InterestCalculationRecord calculationRecord = calculationRepository.findById(calculationId).orElseThrow(
				() -> new LoanProcessingException("Interest calculation record not found: " + calculationId,
						ErrorCode.RESOURCE_NOT_FOUND));

		if (calculationRecord.isPosted()) {
			log.info("Interest calculation already posted: {}", calculationId);
			return calculationRecord.getTransactionId();
		}

		// Generate a deterministic transaction ID for idempotency
		String idempotencyKey = "interest_" + calculationRecord.getLoanId() + "_" + calculationRecord.getFromDate()
				+ "_" + calculationRecord.getToDate();

		UUID transactionId = idempotencyManager.executeIdempotently(idempotencyKey, () -> {
			// Create transaction request
			CreateTransactionRequest request = new CreateTransactionRequest();
			request.setLoanId(calculationRecord.getLoanId());
			request.setAmount(calculationRecord.getInterestAmount());
			request.setType(TransactionType.INTEREST_ACCRUAL);
			request.setNotes(
					"Interest for period " + calculationRecord.getFromDate() + " to " + calculationRecord.getToDate());

			// Create the transaction
			return transactionService.createTransaction(request).getId();
		});

		// Mark the calculation as posted
		calculationRecord.markAsPosted(transactionId);
		calculationRepository.save(calculationRecord);

		log.info("Interest posted for loan {}: {} with transaction ID {}", calculationRecord.getLoanId(),
				calculationRecord.getInterestAmount(), transactionId);

		return transactionId;
	}

	@Override
	public List<InterestCalculationRecord> findCalculationRecordsForLoan(UUID loanId) {
		return calculationRepository.findByLoanId(loanId);
	}

	@Override
	public List<InterestCalculationRecord> findCalculationRecordsForLoanBetweenDates(UUID loanId, LocalDate fromDate,
			LocalDate toDate) {
		return calculationRepository.findByLoanIdAndCalculationDateBetween(loanId, fromDate, toDate);
	}

	@Override
	public InterestCalculationRecord findLatestCalculationRecordForLoan(UUID loanId) {
		return calculationRepository.findLatestByLoanId(loanId).orElseThrow(() -> new LoanProcessingException(
				"No interest calculation records found for loan: " + loanId, ErrorCode.RESOURCE_NOT_FOUND));
	}

	@Override
	public List<UUID> findLoansNeedingInterestCalculation(LocalDate calculationDate, String frequency) {
		// Find all active loans with the specified interest calculation frequency
		List<UUID> result = new ArrayList<>();
		for (Loan loan : loanRepository.findAll()) {
			if (frequency.equals(loan.getInterestCalculationFrequency())
					&& isInterestCalculationDue(loan, calculationDate)) {
				result.add(loan.getId());
			}
		}
		return result;
	}

	@Override
	@Transactional
	public int processInterestCalculations(String frequency, LocalDate calculationDate) {
		// Find loans that need interest calculation
		List<UUID> loanIds = findLoansNeedingInterestCalculation(calculationDate, frequency);

		if (loanIds.isEmpty()) {
			log.info("No loans found needing interest calculation for frequency {} on date {}", frequency,
					calculationDate);
			return 0;
		}

		int processedCount = 0;

		// Process each loan
		for (UUID loanId : loanIds) {
			try {
				// Calculate interest
				InterestCalculationRecord record = calculateInterest(loanId, calculationDate);

				// Post the calculation to create a transaction
				postInterestCalculation(record.getId());

				processedCount++;
			} catch (Exception e) {
				log.error("Error processing interest calculation for loan {}: {}", loanId, e.getMessage(), e);
				// Continue with next loan
			}
		}

		log.info("Processed interest calculations for {} out of {} loans with frequency {} on date {}", processedCount,
				loanIds.size(), frequency, calculationDate);

		return processedCount;
	}

	/**
	 * Determine if interest calculation is due for a loan on the given date
	 * 
	 * @param loan
	 *            The loan
	 * @param calculationDate
	 *            The calculation date
	 * @return True if interest calculation is due
	 */
	private boolean isInterestCalculationDue(Loan loan, LocalDate calculationDate) {
		LocalDate lastCalculationDate = loan.getLastInterestCalculationDate();

		// If no previous calculation, always calculate
		if (lastCalculationDate == null) {
			return true;
		}

		// Check based on frequency
		String frequency = loan.getInterestCalculationFrequency();

		switch (frequency) {
			case "DAILY" :
				// Calculate daily if last calculation was before today
				return lastCalculationDate.isBefore(calculationDate);

			case "WEEKLY" :
				// Calculate weekly if last calculation was 7 or more days ago
				return lastCalculationDate.plusDays(7).compareTo(calculationDate) <= 0;

			case "MONTHLY" :
				// Calculate monthly if last calculation was in a previous month
				return lastCalculationDate.getMonth() != calculationDate.getMonth()
						|| lastCalculationDate.getYear() != calculationDate.getYear();

			default :
				throw new LoanProcessingException("Unsupported interest calculation frequency: " + frequency,
						ErrorCode.UNSUPPORTED_CALCULATION_METHOD);
		}
	}
}
