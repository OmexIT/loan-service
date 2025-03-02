package com.kifiya.assetfinance.loan.dto.product;

import java.math.BigDecimal;

import com.kifiya.assetfinance.loan.enums.ChargeCalculationMethod;
import com.kifiya.assetfinance.loan.enums.ChargeTime;
import com.kifiya.assetfinance.loan.enums.FeeApplicationMethod;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for loan charge configuration
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Charge {
	private String name;
	private BigDecimal amount;
	private BigDecimal percentage;
	private ChargeTime chargeTime;
	private ChargeCalculationMethod calculationMethod;
	private FeeApplicationMethod feeApplicationMethod;
}
