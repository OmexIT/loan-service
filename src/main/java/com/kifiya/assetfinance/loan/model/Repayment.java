package com.kifiya.assetfinance.loan.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import com.kifiya.assetfinance.common.model.Auditable;
import com.kifiya.assetfinance.loan.enums.RepaymentStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a single installment in a loan repayment schedule. This is a child
 * entity of the Loan aggregate.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table("loan_repayment")
@Builder(toBuilder = true)
public class Repayment extends Auditable<String> {
	@Id
	private UUID id;

	@Column("loan_id")
	private UUID loanId;

	@Column("installment_number")
	private Integer installmentNumber;

	@Column("due_date")
	private LocalDate dueDate;

	@Column("principal_amount")
	private BigDecimal principalAmount;

	@Column("interest_amount")
	private BigDecimal interestAmount;

	@Column("fee_amount")
	private BigDecimal feeAmount;

	@Column("penalty_amount")
	private BigDecimal penaltyAmount;

	@Column("total_amount")
	private BigDecimal totalAmount;

	@Column("paid_amount")
	private BigDecimal paidAmount;

	@Column("paid_date")
	private LocalDate paidDate;

	@Column("principal_paid")
	private BigDecimal principalPaid;

	@Column("interest_paid")
	private BigDecimal interestPaid;

	@Column("fees_paid")
	private BigDecimal feesPaid;

	@Column("penalties_paid")
	private BigDecimal penaltiesPaid;

	@Column("status")
	private String statusStr;

	@Transient
	private RepaymentStatus status;

	@Column("outstanding_amount")
	private BigDecimal outstandingAmount;

	@Transient
	private Integer daysLate;

	// Getters and setters for the enum fields
	public RepaymentStatus getStatus() {
		if (status == null && statusStr != null) {
			try {
				status = RepaymentStatus.valueOf(statusStr);
			} catch (IllegalArgumentException e) {
				// Handle invalid enum value
			}
		}
		return status;
	}

	public void setStatus(RepaymentStatus status) {
		this.status = status;
		this.statusStr = status != null ? status.name() : null;
	}

	/**
	 * Calculates the days late based on the current date and due date
	 * 
	 * @return the number of days late, or 0 if not late
	 */
	public int calculateDaysLate() {
		if (dueDate == null) {
			return 0;
		}

		LocalDate today = LocalDate.now();
		if (today.isAfter(dueDate)
				&& (getStatus() == RepaymentStatus.PENDING || getStatus() == RepaymentStatus.PARTIALLY_PAID)) {
			return (int) ChronoUnit.DAYS.between(dueDate, today);
		}

		return 0;
	}

	/**
	 * Updates the payment status based on the paid amount
	 */
	public void updatePaymentStatus() {
		if (paidAmount == null) {
			paidAmount = BigDecimal.ZERO;
		}

		if (totalAmount == null) {
			totalAmount = BigDecimal.ZERO;
		}

		outstandingAmount = totalAmount.subtract(paidAmount);

		if (paidAmount.compareTo(BigDecimal.ZERO) == 0) {
			if (dueDate != null && LocalDate.now().isAfter(dueDate)) {
				setStatus(RepaymentStatus.OVERDUE);
			} else {
				setStatus(RepaymentStatus.PENDING);
			}
		} else if (paidAmount.compareTo(totalAmount) < 0) {
			setStatus(RepaymentStatus.PARTIALLY_PAID);
		} else {
			setStatus(RepaymentStatus.PAID);
		}
	}

	/**
	 * Applies a payment to this installment
	 * 
	 * @param amount
	 *                        the total payment amount
	 * @param paymentDate
	 *                        the payment date
	 * @param principalAmount
	 *                        the principal portion
	 * @param interestAmount
	 *                        the interest portion
	 * @param feeAmount
	 *                        the fee portion
	 * @param penaltyAmount
	 *                        the penalty portion
	 * @return the remaining amount after applying to this installment
	 */
	public BigDecimal applyPayment(BigDecimal amount, LocalDate paymentDate, BigDecimal principalAmount,
			BigDecimal interestAmount, BigDecimal feeAmount, BigDecimal penaltyAmount) {
		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			return BigDecimal.ZERO;
		}

		// Initialize paid amounts if null
		if (paidAmount == null) {
			paidAmount = BigDecimal.ZERO;
		}

		if (principalPaid == null) {
			principalPaid = BigDecimal.ZERO;
		}

		if (interestPaid == null) {
			interestPaid = BigDecimal.ZERO;
		}

		if (feesPaid == null) {
			feesPaid = BigDecimal.ZERO;
		}

		if (penaltiesPaid == null) {
			penaltiesPaid = BigDecimal.ZERO;
		}

		// Calculate how much can be applied to this installment
		BigDecimal outstandingAmount = totalAmount.subtract(paidAmount);
		BigDecimal amountToApply = amount.min(outstandingAmount);

		// Update paid amounts
		paidAmount = paidAmount.add(amountToApply);
		principalPaid = principalPaid.add(principalAmount);
		interestPaid = interestPaid.add(interestAmount);
		feesPaid = feesPaid.add(feeAmount);
		penaltiesPaid = penaltiesPaid.add(penaltyAmount);

		// Update paid date if this is the first payment or a full payment
		if (this.paidDate == null || paidAmount.compareTo(totalAmount) >= 0) {
			this.paidDate = paymentDate;
		}

		// Update payment status
		updatePaymentStatus();

		// Return remaining amount
		return amount.subtract(amountToApply);
	}

	// Custom builder to ensure statusStr is set
	public static class RepaymentBuilder {
		public RepaymentBuilder status(RepaymentStatus status) {
			this.status = status;
			if (status != null) {
				this.statusStr = status.name();
			}
			return this;
		}
	}

	/**
	 * Initializes the repayment with default values
	 */
	public void initialize() {
		if (id == null) {
			id = UUID.randomUUID();
		}

		if (principalAmount == null) {
			principalAmount = BigDecimal.ZERO;
		}

		if (interestAmount == null) {
			interestAmount = BigDecimal.ZERO;
		}

		if (feeAmount == null) {
			feeAmount = BigDecimal.ZERO;
		}

		if (penaltyAmount == null) {
			penaltyAmount = BigDecimal.ZERO;
		}

		if (totalAmount == null) {
			totalAmount = principalAmount.add(interestAmount).add(feeAmount).add(penaltyAmount);
		}

		if (paidAmount == null) {
			paidAmount = BigDecimal.ZERO;
		}

		if (principalPaid == null) {
			principalPaid = BigDecimal.ZERO;
		}

		if (interestPaid == null) {
			interestPaid = BigDecimal.ZERO;
		}

		if (feesPaid == null) {
			feesPaid = BigDecimal.ZERO;
		}

		if (penaltiesPaid == null) {
			penaltiesPaid = BigDecimal.ZERO;
		}

		if (outstandingAmount == null) {
			outstandingAmount = totalAmount.subtract(paidAmount);
		}

		if (getStatus() == null) {
			setStatus(RepaymentStatus.PENDING);
		}
	}
}
