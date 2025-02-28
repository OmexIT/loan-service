package com.kifiya.assetfinance.loan.exception;

import com.kifiya.assetfinance.common.enums.ErrorCode;

/**
 * Exception for loan processing errors
 */
public class LoanProcessingException extends RuntimeException {

	private final ErrorCode errorCode;

	public LoanProcessingException(String message, ErrorCode errorCode) {
		super(message);
		this.errorCode = errorCode;
	}

	public ErrorCode getErrorCode() {
		return errorCode;
	}
}
