package com.kifiya.assetfinance.loan.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import com.kifiya.assetfinance.loan.dto.LoanApplicationDto;
import com.kifiya.assetfinance.loan.dto.LoanDetailsDto;
import com.kifiya.assetfinance.loan.dto.transaction.CreateTransactionRequest;
import com.kifiya.assetfinance.loan.dto.transaction.LoanTransactionDto;
import com.kifiya.assetfinance.loan.dto.transaction.TransactionHistoryFilters;
import com.kifiya.assetfinance.loan.dto.transaction.TransactionHistoryResponse;
import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.enums.TransactionType;
import com.kifiya.assetfinance.loan.model.Repayment;

/**
 * Service interface for managing loans
 */
public interface LoanService {

	// Loan lifecycle methods
	LoanDetailsDto applyForLoan(LoanApplicationDto application);

	LoanDetailsDto approveLoan(UUID loanId);

	LoanDetailsDto rejectLoan(UUID loanId, String rejectionReason);

	LoanDetailsDto disburseLoan(UUID loanId, Instant disbursementDate);

	LoanDetailsDto closeLoan(UUID loanId);

	LoanDetailsDto writeOffLoan(UUID loanId, String writeOffReason);

	// Loan query methods
	LoanDetailsDto getLoanById(UUID loanId);

	List<LoanDetailsDto> getLoansByCustomerId(UUID customerId);

	List<LoanDetailsDto> getLoansByStatus(LoanStatus status);

	// Repayment methods
	List<Repayment> getRepaymentSchedule(UUID loanId);

	LoanDetailsDto recordRepayment(UUID loanId, BigDecimal amount, ZonedDateTime paymentDate);

	LoanDetailsDto recalculateLoanSchedule(UUID loanId);

	LoanDetailsDto waiveCharge(UUID loanId, UUID chargeId);

	// Transaction methods
	LoanTransactionDto createTransaction(CreateTransactionRequest request);

	LoanTransactionDto reverseTransaction(UUID transactionId, String notes);

	LoanTransactionDto getTransactionById(UUID transactionId);

	List<LoanTransactionDto> getTransactionsByType(UUID loanId, TransactionType type);

	List<LoanTransactionDto> getTransactionsByDateRange(UUID loanId, Instant startDate, Instant endDate);

	List<LoanTransactionDto> getTransactionsByRepaymentId(UUID repaymentId);

	TransactionHistoryResponse getTransactionHistory(UUID loanId, TransactionHistoryFilters filters, int page,
			int size);
}
