package com.kifiya.assetfinance.loan.controller;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.kifiya.assetfinance.loan.dto.LoanApplicationDto;
import com.kifiya.assetfinance.loan.dto.LoanDetailsDto;
import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.model.Repayment;
import com.kifiya.assetfinance.loan.service.LoanService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller for managing loans
 */
@RestController
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
@Slf4j
public class LoanController {

	private final LoanService loanService;

	@PostMapping
	public ResponseEntity<LoanDetailsDto> applyForLoan(@RequestBody LoanApplicationDto application) {
		log.info("Applying for loan for customer: {}", application.getCustomerId());
		return ResponseEntity.ok(loanService.applyForLoan(application));
	}

	@GetMapping("/{loanId}")
	public ResponseEntity<LoanDetailsDto> getLoanById(@PathVariable UUID loanId) {
		return ResponseEntity.ok(loanService.getLoanById(loanId));
	}

	@GetMapping("/customer/{customerId}")
	public ResponseEntity<List<LoanDetailsDto>> getLoansByCustomerId(@PathVariable UUID customerId) {
		return ResponseEntity.ok(loanService.getLoansByCustomerId(customerId));
	}

	@GetMapping("/status/{status}")
	public ResponseEntity<List<LoanDetailsDto>> getLoansByStatus(@PathVariable LoanStatus status) {
		return ResponseEntity.ok(loanService.getLoansByStatus(status));
	}

	@PostMapping("/{loanId}/approve")
	public ResponseEntity<LoanDetailsDto> approveLoan(@PathVariable UUID loanId) {
		log.info("Approving loan: {}", loanId);
		return ResponseEntity.ok(loanService.approveLoan(loanId));
	}

	@PostMapping("/{loanId}/reject")
	public ResponseEntity<LoanDetailsDto> rejectLoan(@PathVariable UUID loanId,
			@RequestParam(required = false) String reason) {
		log.info("Rejecting loan: {}", loanId);
		return ResponseEntity.ok(loanService.rejectLoan(loanId, reason));
	}

	@PostMapping("/{loanId}/disburse")
	public ResponseEntity<LoanDetailsDto> disburseLoan(@PathVariable UUID loanId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime disbursementDateTime) {
		log.info("Disbursing loan: {}", loanId);
		Instant disbursementDate = disbursementDateTime != null ? disbursementDateTime.toInstant() : null;
		return ResponseEntity.ok(loanService.disburseLoan(loanId, disbursementDate));
	}

	@PostMapping("/{loanId}/repayment")
	public ResponseEntity<LoanDetailsDto> recordRepayment(@PathVariable UUID loanId,
			@RequestParam java.math.BigDecimal amount,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paymentDate) {
		log.info("Recording repayment of {} for loan: {}", amount, loanId);
		return ResponseEntity.ok(loanService.recordRepayment(loanId, amount, paymentDate));
	}

	@PostMapping("/{loanId}/charges/{chargeId}/waive")
	public ResponseEntity<LoanDetailsDto> waiveCharge(@PathVariable UUID loanId, @PathVariable UUID chargeId) {
		log.info("Waiving charge: {} for loan: {}", chargeId, loanId);
		return ResponseEntity.ok(loanService.waiveCharge(loanId, chargeId));
	}

	@PostMapping("/{loanId}/write-off")
	public ResponseEntity<LoanDetailsDto> writeOffLoan(@PathVariable UUID loanId,
			@RequestParam(required = false) String reason) {
		log.info("Writing off loan: {}", loanId);
		return ResponseEntity.ok(loanService.writeOffLoan(loanId, reason));
	}

	@PostMapping("/{loanId}/close")
	public ResponseEntity<LoanDetailsDto> closeLoan(@PathVariable UUID loanId) {
		log.info("Closing loan: {}", loanId);
		return ResponseEntity.ok(loanService.closeLoan(loanId));
	}

	@GetMapping("/{loanId}/schedule")
	public ResponseEntity<List<Repayment>> getRepaymentSchedule(@PathVariable UUID loanId) {
		return ResponseEntity.ok(loanService.getRepaymentSchedule(loanId));
	}

	@PostMapping("/{loanId}/recalculate-schedule")
	public ResponseEntity<LoanDetailsDto> recalculateLoanSchedule(@PathVariable UUID loanId) {
		log.info("Recalculating schedule for loan: {}", loanId);
		return ResponseEntity.ok(loanService.recalculateLoanSchedule(loanId));
	}
}
