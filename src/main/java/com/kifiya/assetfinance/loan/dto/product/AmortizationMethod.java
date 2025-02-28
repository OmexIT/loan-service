package com.kifiya.assetfinance.loan.dto.product;

/**
 * Represents the method used to calculate loan repayment installments
 */
public enum AmortizationMethod {
	EQUAL_INSTALLMENTS, // Equal monthly installments (EMI)
	EQUAL_PRINCIPAL // Equal principal payments with reducing interest
}
