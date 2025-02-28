package com.kifiya.assetfinance.loan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.model.LoanCharge;
import com.kifiya.assetfinance.loan.model.Repayment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for loan details
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanDetailsDto {
	private UUID id;
	private UUID customerId;
	private UUID productId;
	private String productName;
	private String accountNumber;
	private BigDecimal principal;
	private BigDecimal interestRate;
	private Integer termInDays;
	private LocalDate disbursementDate;
	private LocalDate maturityDate;
	private LoanStatus status;
	private Set<LoanCharge> charges;
	private Set<Repayment> repaymentSchedule;
	private BigDecimal outstandingPrincipal;
	private BigDecimal outstandingInterest;
	private BigDecimal totalOutstanding;
	private LocalDate nextPaymentDueDate;
	private Integer completedInstallments;
	private Integer remainingInstallments;
}
