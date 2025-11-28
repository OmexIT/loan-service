package com.kifiya.assetfinance.loan.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

import com.kifiya.assetfinance.common.model.Auditable;
import com.kifiya.assetfinance.loan.enums.LoanStatus;
import com.kifiya.assetfinance.loan.enums.RepaymentStatus;

/**
 * Represents a loan instance created from a loan product. This is the aggregate
 * root entity for the loan domain.
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table("loans")
@Builder(toBuilder = true)
public class Loan extends Auditable<String> {
	// Identity
	@Id
	private UUID id;

	@Column("account_number")
	private String accountNumber;

	// Core loan details
	@Column("customer_id")
	private UUID customerId;

	@Column("product_id")
	private UUID productId;

	private BigDecimal principal;

	@Column("interest_rate")
	private BigDecimal interestRate;

	@Column("term_in_days")
	private Integer termInDays;

	@Column("disbursement_date")
	private LocalDate disbursementDate;

	@Column("maturity_date")
	private LocalDate maturityDate;

	@Column("status")
	private String statusStr;

	@Transient
	private LoanStatus status;

	// Child entities
	@MappedCollection(idColumn = "loan_id")
	@Builder.Default
	private Set<LoanCharge> charges = new HashSet<>();

	@MappedCollection(idColumn = "loan_id")
	@Builder.Default
	private Set<Repayment> repaymentSchedule = new HashSet<>();

	@MappedCollection(idColumn = "loan_id")
	@Builder.Default
	private Set<LoanTransaction> transactions = new HashSet<>();

	// Balance tracking
	@Column("outstanding_principal")
	private BigDecimal outstandingPrincipal;

	@Column("outstanding_interest")
	private BigDecimal outstandingInterest;

	@Column("outstanding_fees")
	private BigDecimal outstandingFees;

	@Column("outstanding_penalties")
	private BigDecimal outstandingPenalties;

	@Column("total_outstanding")
	private BigDecimal totalOutstanding;

	// Schedule tracking
	@Column("next_payment_due_date")
	private LocalDate nextPaymentDueDate;

	@Column("completed_installments")
	private Integer completedInstallments;

	@Column("remaining_installments")
	private Integer remainingInstallments;

	// Interest calculation and schedule management
	@Column("interest_calculation_frequency")
	private String interestCalculationFrequency;

	@Column("interest_calculation_method")
	private String interestCalculationMethod;

	@Column("amortization_method")
	private String amortizationMethod;

	@Column("schedule_adjustment_strategy")
	private String scheduleAdjustmentStrategy;

	@Column("payment_allocation_strategy")
	private String paymentAllocationStrategy;

	@Column("last_interest_calculation_date")
	private LocalDate lastInterestCalculationDate;

	@Column("needs_schedule_evaluation")
	private boolean needsScheduleEvaluation;

	@Column("current_schedule_version")
	private Integer currentScheduleVersion;

	// Security fields
	@Transient
	private String department;

	@Transient
	private String securityLevel;

	// Optimistic locking
	@Version
	private Long version;

	// Getters and setters for the enum fields
	public LoanStatus getStatus() {
		if (status == null && statusStr != null) {
			try {
				status = LoanStatus.valueOf(statusStr);
			} catch (IllegalArgumentException e) {
				// Handle invalid enum value
			}
		}
		return status;
	}

	public void setStatus(LoanStatus status) {
		this.status = status;
		this.statusStr = status != null ? status.name() : null;
	}

	// Custom builder to ensure statusStr is set
	public static class LoanBuilder {
		public LoanBuilder status(LoanStatus status) {
			this.status = status;
			if (status != null) {
				this.statusStr = status.name();
			}
			return this;
		}
	}

	// Child entity management methods
	public void addCharge(LoanCharge charge) {
		charge.setLoanId(this.id);
		charges.add(charge);
	}

	public void removeCharge(LoanCharge charge) {
		charges.remove(charge);
	}

	public void addRepayment(Repayment repayment) {
		repayment.setLoanId(this.id);
		repaymentSchedule.add(repayment);
	}

	public void removeRepayment(Repayment repayment) {
		repaymentSchedule.remove(repayment);
	}

	public void addTransaction(LoanTransaction transaction) {
		transaction.setLoanId(this.id);
		transactions.add(transaction);
	}

	public void removeTransaction(LoanTransaction transaction) {
		transactions.remove(transaction);
	}

	public void updateRepaymentSchedule(Set<Repayment> newSchedule) {
		repaymentSchedule.clear();
		newSchedule.forEach(this::addRepayment);
	}

	public void updateCharges(Set<LoanCharge> newCharges) {
		charges.clear();
		newCharges.forEach(this::addCharge);
	}

	// Helper methods for aggregate operations
	public void updateBalances() {
		// Get latest transaction for balances
		Optional<LoanTransaction> lastTx = transactions.stream().filter(tx -> !tx.isReversed())
				.max(Comparator.comparing(LoanTransaction::getTransactionDate));

		this.outstandingPrincipal = lastTx.map(LoanTransaction::getOutstandingPrincipal).orElse(this.principal);
		this.outstandingInterest = lastTx.map(LoanTransaction::getOutstandingInterest).orElse(BigDecimal.ZERO);
		this.outstandingFees = lastTx.map(LoanTransaction::getOutstandingFees).orElse(BigDecimal.ZERO);
		this.outstandingPenalties = lastTx.map(LoanTransaction::getOutstandingPenalties).orElse(BigDecimal.ZERO);

		// Calculate total outstanding
		this.totalOutstanding = this.outstandingPrincipal.add(this.outstandingInterest).add(this.outstandingFees)
				.add(this.outstandingPenalties);

		// Update next payment due date
		this.nextPaymentDueDate = repaymentSchedule.stream().filter(r -> r.getStatus() == RepaymentStatus.PENDING)
				.map(r -> LocalDate.ofInstant(r.getDueDate(), java.time.ZoneId.systemDefault()))
				.min(LocalDate::compareTo).orElse(null);

		// Update installment counts
		this.completedInstallments = (int) repaymentSchedule.stream().filter(r -> r.getStatus() == RepaymentStatus.PAID)
				.count();
		this.remainingInstallments = repaymentSchedule.size() - this.completedInstallments;
	}

	public void applyAuditingToAggregate(String auditor) {
		applyAuditInfoRecursively(auditor, charges, repaymentSchedule, transactions);
	}
}
