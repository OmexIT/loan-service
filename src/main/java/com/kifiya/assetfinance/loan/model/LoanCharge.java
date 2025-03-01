package com.kifiya.assetfinance.loan.model;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import com.kifiya.assetfinance.common.model.Auditable;
import com.kifiya.assetfinance.loan.enums.ChargeCalculationMethod;
import com.kifiya.assetfinance.loan.enums.ChargeTime;

import lombok.*;

/**
 * Represents a loan charge. This is a child entity of the Loan aggregate.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table("loan_charges")
@Builder(toBuilder = true)
public class LoanCharge extends Auditable<String> {
	@Id
	private UUID id;
	private UUID loanId;
	private String name;
	private BigDecimal amount;
	private BigDecimal percentage;

	@Column("charge_time")
	private String chargeTimeStr;

	@Transient
	private ChargeTime chargeTime;

	@Column("calculation_method")
	private String calculationMethodStr;

	@Transient
	private ChargeCalculationMethod calculationMethod;

	private boolean paid;
	private boolean waived;

	// Getters and setters for the ChargeTime enum
	public ChargeTime getChargeTime() {
		if (chargeTime == null && chargeTimeStr != null) {
			try {
				chargeTime = ChargeTime.valueOf(chargeTimeStr);
			} catch (IllegalArgumentException e) {
				// Handle invalid enum value
			}
		}
		return chargeTime;
	}

	public void setChargeTime(ChargeTime chargeTime) {
		this.chargeTime = chargeTime;
		if (chargeTime != null) {
			this.chargeTimeStr = chargeTime.name();
		}
	}

	// Getters and setters for the ChargeCalculationMethod enum
	public ChargeCalculationMethod getCalculationMethod() {
		if (calculationMethod == null && calculationMethodStr != null) {
			try {
				calculationMethod = ChargeCalculationMethod.valueOf(calculationMethodStr);
			} catch (IllegalArgumentException e) {
				// Handle invalid enum value
			}
		}
		return calculationMethod;
	}

	public void setCalculationMethod(ChargeCalculationMethod calculationMethod) {
		this.calculationMethod = calculationMethod;
		if (calculationMethod != null) {
			this.calculationMethodStr = calculationMethod.name();
		}
	}

	// Custom builder to ensure string representations are set
	public static class LoanChargeBuilder {
		public LoanChargeBuilder chargeTime(ChargeTime chargeTime) {
			this.chargeTime = chargeTime;
			if (chargeTime != null) {
				this.chargeTimeStr = chargeTime.name();
			}
			return this;
		}

		public LoanChargeBuilder calculationMethod(ChargeCalculationMethod calculationMethod) {
			this.calculationMethod = calculationMethod;
			if (calculationMethod != null) {
				this.calculationMethodStr = calculationMethod.name();
			}
			return this;
		}
	}
}
