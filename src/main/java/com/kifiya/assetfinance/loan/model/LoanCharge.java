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
import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * Represents a loan charge. This is a child entity of the Loan aggregate.
 */
@EqualsAndHashCode(callSuper = true)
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

	@Column("fee_application_method")
	private String feeApplicationMethodStr;

	@Transient
	private FeeApplicationMethod feeApplicationMethod;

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

	// Getters and setters for the FeeApplicationMethod enum
	public FeeApplicationMethod getFeeApplicationMethod() {
		if (feeApplicationMethod == null && feeApplicationMethodStr != null) {
			try {
				feeApplicationMethod = FeeApplicationMethod.valueOf(feeApplicationMethodStr);
			} catch (IllegalArgumentException e) {
				// Handle invalid enum value
			}
		}
		return feeApplicationMethod;
	}

	public void setFeeApplicationMethod(FeeApplicationMethod feeApplicationMethod) {
		this.feeApplicationMethod = feeApplicationMethod;
		if (feeApplicationMethod != null) {
			this.feeApplicationMethodStr = feeApplicationMethod.name();
		}
	}

	/**
	 * Checks if the fee application method can be changed
	 * 
	 * @return true if the charge is not paid and not waived
	 */
	public boolean canChangeFeeApplicationMethod() {
		return !paid && !waived;
	}

	/**
	 * Calculates the charge amount based on the calculation method and context
	 *
	 * @param context
	 *            The context containing all necessary values for calculation
	 * @return The calculated charge amount
	 */
	public BigDecimal calculateAmount(ChargeCalculationMethod.LoanChargeCalculationContext context) {
		if (this.calculationMethod == null) {
			return this.amount != null ? this.amount : BigDecimal.ZERO;
		}
		return this.calculationMethod.calculateCharge(context);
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

		public LoanChargeBuilder feeApplicationMethod(FeeApplicationMethod feeApplicationMethod) {
			this.feeApplicationMethod = feeApplicationMethod;
			if (feeApplicationMethod != null) {
				this.feeApplicationMethodStr = feeApplicationMethod.name();
			}
			return this;
		}
	}
}
