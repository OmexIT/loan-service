package com.kifiya.assetfinance.loan.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import com.kifiya.assetfinance.common.model.Auditable;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity representing an interest calculation record
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Table("interest_calculation_records")
public class InterestCalculationRecord extends Auditable<String> {

	@Id
	private UUID id;
	private UUID loanId;
	private LocalDate calculationDate;
	private LocalDate fromDate;
	private LocalDate toDate;
	private BigDecimal principalAmount;
	private BigDecimal interestRate;
	private BigDecimal interestAmount;
	private String calculationMethod;
	private boolean posted;
	private UUID transactionId;
	// createdAt is now provided by Auditable<String> as createdOn

	/**
	 * Create a new interest calculation record
	 * 
	 * @param loanId
	 *                          The loan ID
	 * @param calculationDate
	 *                          The calculation date
	 * @param fromDate
	 *                          The from date
	 * @param toDate
	 *                          The to date
	 * @param principalAmount
	 *                          The principal amount
	 * @param interestRate
	 *                          The interest rate
	 * @param interestAmount
	 *                          The interest amount
	 * @param calculationMethod
	 *                          The calculation method
	 * @return The interest calculation record
	 */
	public static InterestCalculationRecord create(UUID loanId, LocalDate calculationDate, LocalDate fromDate,
			LocalDate toDate, BigDecimal principalAmount, BigDecimal interestRate, BigDecimal interestAmount,
			String calculationMethod) {
		return InterestCalculationRecord.builder().id(UUID.randomUUID()).loanId(loanId).calculationDate(calculationDate)
				.fromDate(fromDate).toDate(toDate).principalAmount(principalAmount).interestRate(interestRate)
				.interestAmount(interestAmount).calculationMethod(calculationMethod).posted(false).build();
	}

	/**
	 * Mark the record as posted
	 * 
	 * @param transactionId
	 *                      The transaction ID
	 */
	public void markAsPosted(UUID transactionId) {
		this.posted = true;
		this.transactionId = transactionId;
	}
}
