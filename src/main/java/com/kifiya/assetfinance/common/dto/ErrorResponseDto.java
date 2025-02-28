package com.kifiya.assetfinance.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

import com.kifiya.assetfinance.common.enums.ErrorCode;

/**
 * Error
 *
 * <p>
 * Complex type that contains error details for a REST API calls.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponseDto {
	private ErrorCode errorCode;

	/** Short, human-readable summary of the problem. */
	private String errorMessage;
	private String source;
	private String details;
	private String stackTrace;
	private List<ValidationError> validationErrors;

	public record ValidationError(String field, String message) {
	}
}
