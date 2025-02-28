package com.kifiya.assetfinance.common.enums;

/**
 * Error codes for API responses
 */
public enum ErrorCode {
	// Authentication and Authorization errors
	UNAUTHORIZED, FORBIDDEN,

	// Resource errors
	RESOURCE_NOT_FOUND,

	// Validation errors
	VALIDATION_ERROR,

	// Processing errors
	PROCESSING_ERROR, TRANSACTION_SAVE_FAILED,

	// System errors
	INTERNAL_SERVER_ERROR,

	// Business logic errors
	BUSINESS_RULE_VIOLATION,

	// Loan specific errors
	INELIGIBLE_CUSTOMER, INVALID_LOAN_STATUS, NO_OUTSTANDING_REPAYMENTS, CHARGE_ALREADY_PAID, CHARGE_ALREADY_WAIVED, LOAN_NOT_FULLY_PAID, ALREADY_REVERSED, INVALID_AMOUNT_COMPONENTS, MAX_ACTIVE_OFFERS_EXCEEDED,

	// Interest calculation errors
	INVALID_CALCULATION_PERIOD, OPERATION_IN_PROGRESS, UNSUPPORTED_CALCULATION_METHOD
}
