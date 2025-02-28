package com.kifiya.assetfinance.loan.controller;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.kifiya.assetfinance.loan.dto.transaction.CreateTransactionRequest;
import com.kifiya.assetfinance.loan.dto.transaction.LoanTransactionDto;
import com.kifiya.assetfinance.loan.dto.transaction.TransactionHistoryFilters;
import com.kifiya.assetfinance.loan.dto.transaction.TransactionHistoryResponse;
import com.kifiya.assetfinance.loan.enums.TransactionType;
import com.kifiya.assetfinance.loan.service.LoanService;

import lombok.RequiredArgsConstructor;

/**
 * REST controller for managing loan transactions
 */
@RestController
@RequestMapping("/api/v1/loans/{loanId}/transactions")
@RequiredArgsConstructor
public class LoanTransactionController {

	private final LoanService loanService;

	@PostMapping
	public ResponseEntity<LoanTransactionDto> createTransaction(@PathVariable UUID loanId,
			@RequestBody CreateTransactionRequest request) {
		request.setLoanId(loanId);
		return ResponseEntity.ok(loanService.createTransaction(request));
	}

	@PostMapping("/{transactionId}/reverse")
	public ResponseEntity<LoanTransactionDto> reverseTransaction(@PathVariable UUID loanId,
			@PathVariable UUID transactionId, @RequestParam(required = false) String notes) {
		return ResponseEntity.ok(loanService.reverseTransaction(transactionId, notes));
	}

	@GetMapping("/{transactionId}")
	public ResponseEntity<LoanTransactionDto> getTransactionById(@PathVariable UUID loanId,
			@PathVariable UUID transactionId) {
		return ResponseEntity.ok(loanService.getTransactionById(transactionId));
	}

	@GetMapping("/type/{type}")
	public ResponseEntity<List<LoanTransactionDto>> getTransactionsByType(@PathVariable UUID loanId,
			@PathVariable TransactionType type) {
		return ResponseEntity.ok(loanService.getTransactionsByType(loanId, type));
	}

	@GetMapping("/date-range")
	public ResponseEntity<List<LoanTransactionDto>> getTransactionsByDateRange(@PathVariable UUID loanId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate) {
		return ResponseEntity.ok(loanService.getTransactionsByDateRange(loanId, startDate, endDate));
	}

	@GetMapping("/repayment/{repaymentId}")
	public ResponseEntity<List<LoanTransactionDto>> getTransactionsByRepaymentId(@PathVariable UUID loanId,
			@PathVariable UUID repaymentId) {
		return ResponseEntity.ok(loanService.getTransactionsByRepaymentId(repaymentId));
	}

	@GetMapping
	public ResponseEntity<TransactionHistoryResponse> getTransactionHistory(@PathVariable UUID loanId,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate,
			@RequestParam(defaultValue = "transactionDate") String sortField,
			@RequestParam(defaultValue = "desc") String sortDirection) {

		TransactionHistoryFilters filters = TransactionHistoryFilters.builder().startDate(startDate).endDate(endDate)
				.sortField(sortField).sortDirection(sortDirection).build();

		return ResponseEntity.ok(loanService.getTransactionHistory(loanId, filters, page, size));
	}
}
