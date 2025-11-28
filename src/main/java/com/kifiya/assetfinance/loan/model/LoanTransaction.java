package com.kifiya.assetfinance.loan.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

import com.kifiya.assetfinance.common.model.Auditable;
import com.kifiya.assetfinance.loan.enums.TransactionType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * Represents a loan transaction. This is a child entity of the Loan aggregate.
 * Captures all financial events related to a loan with proper allocation and
 * tracking.
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table("loan_transactions")
@Builder(toBuilder = true)
public class LoanTransaction extends Auditable<String> {
	@Id
	private UUID id;
	private UUID loanId;

	@Column("transaction_type")
	private TransactionType type;

	private Instant transactionDate;
	private BigDecimal amount;

	// Payment allocation components
	@Column("principal_portion")
	private BigDecimal principalPortion;

	@Column("interest_portion")
	private BigDecimal interestPortion;

	@Column("fee_portion")
	private BigDecimal feePortion;

	@Column("penalty_portion")
	private BigDecimal penaltyPortion;

	// Running balances
	@Column("outstanding_principal")
	private BigDecimal outstandingPrincipal;

	@Column("outstanding_interest")
	private BigDecimal outstandingInterest;

	@Column("outstanding_fees")
	private BigDecimal outstandingFees;

	@Column("outstanding_penalties")
	private BigDecimal outstandingPenalties;

	// Reversal tracking
	@Column("reversed")
	private boolean reversed;

	@Column("reversal_transaction_id")
	private UUID reversalTransactionId;

	private String notes;

	@MappedCollection(idColumn = "transaction_id")
	@Builder.Default
	private Set<AffectedRepayment> affectedRepayments = new HashSet<>();

	// Audit fields are now provided by Auditable<String>

	public Set<UUID> getAffectedRepaymentIds() {
		return affectedRepayments.stream().map(AffectedRepayment::getRepaymentId).collect(Collectors.toSet());
	}

	public void setAffectedRepaymentIds(Set<UUID> repaymentIds) {
		this.affectedRepayments = repaymentIds.stream().map(affectedRepaymentId -> {
			AffectedRepayment ar = new AffectedRepayment();
			ar.setId(UUID.randomUUID());
			ar.setRepaymentId(affectedRepaymentId);
			return ar;
		}).collect(Collectors.toSet());
	}

	/**
	 * Determines if this transaction is a credit transaction (increases borrower's
	 * balance or decreases what they owe)
	 */
	public boolean isCredit() {
		return type != null && type.isCredit();
	}

	/**
	 * Determines if this transaction is a debit transaction (decreases borrower's
	 * balance or increases what they owe)
	 */
	public boolean isDebit() {
		return type != null && type.isDebit();
	}

	/**
	 * Initializes the transaction with default values
	 */
	public void initialize() {
		if (id == null) {
			id = UUID.randomUUID();
		}

		if (transactionDate == null) {
			transactionDate = Instant.now();
		}

		if (principalPortion == null) {
			principalPortion = BigDecimal.ZERO;
		}

		if (interestPortion == null) {
			interestPortion = BigDecimal.ZERO;
		}

		if (feePortion == null) {
			feePortion = BigDecimal.ZERO;
		}

		if (penaltyPortion == null) {
			penaltyPortion = BigDecimal.ZERO;
		}

		if (outstandingFees == null) {
			outstandingFees = BigDecimal.ZERO;
		}

		if (outstandingPenalties == null) {
			outstandingPenalties = BigDecimal.ZERO;
		}
	}

	/**
	 * Validates that the sum of all portions equals the total amount
	 * 
	 * @return true if valid, false otherwise
	 */
	public boolean validateAmountComponents() {
		if (amount == null || principalPortion == null || interestPortion == null || feePortion == null
				|| penaltyPortion == null) {
			return false;
		}

		BigDecimal sum = principalPortion.add(interestPortion).add(feePortion).add(penaltyPortion);
		return sum.compareTo(amount) == 0;
	}

	@Data
	@NoArgsConstructor
	@Table("loan_transaction_affected_repayments")
	public static class AffectedRepayment {
		@Id
		private UUID id;
		private UUID repaymentId;
	}
}
