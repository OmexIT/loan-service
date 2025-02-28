package com.kifiya.assetfinance.loan.exception;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;

import com.kifiya.assetfinance.common.dto.ErrorResponseDto;
import com.kifiya.assetfinance.common.dto.ErrorResponseDto.ValidationError;
import com.kifiya.assetfinance.common.enums.ErrorCode;
import com.kifiya.assetfinance.common.exception.ResourceNotFoundException;

import lombok.extern.slf4j.Slf4j;

/**
 * Global exception handler for the application Handles all exceptions and
 * returns appropriate error responses
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ErrorResponseDto> handleAccessDeniedException(AccessDeniedException ex, WebRequest request) {
		ErrorResponseDto errorResponse = ErrorResponseDto.builder().errorCode(ErrorCode.FORBIDDEN)
				.errorMessage("You do not have permission to perform this operation")
				.source(request.getDescription(false)).details("Access denied to the requested resource").build();

		return new ResponseEntity<>(errorResponse, HttpStatus.FORBIDDEN);
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ErrorResponseDto> handleAuthenticationException(AuthenticationException ex,
			WebRequest request) {
		ErrorResponseDto errorResponse = ErrorResponseDto.builder().errorCode(ErrorCode.UNAUTHORIZED)
				.errorMessage("Authentication failed").source(request.getDescription(false))
				.details("Invalid credentials or token").build();

		return new ResponseEntity<>(errorResponse, HttpStatus.UNAUTHORIZED);
	}

	@ExceptionHandler(LoanProcessingException.class)
	public ResponseEntity<ErrorResponseDto> handleLoanProcessingException(LoanProcessingException ex,
			WebRequest request) {
		ErrorResponseDto errorResponse = ErrorResponseDto.builder().errorCode(ex.getErrorCode())
				.errorMessage(ex.getMessage()).source(request.getDescription(false))
				.details("Error occurred during loan processing").build();

		return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ErrorResponseDto> handleResourceNotFoundException(ResourceNotFoundException ex,
			WebRequest request) {
		ErrorResponseDto errorResponse = ErrorResponseDto.builder().errorCode(ErrorCode.RESOURCE_NOT_FOUND)
				.errorMessage(ex.getMessage()).source(request.getDescription(false))
				.details("The requested resource could not be found").build();

		return new ResponseEntity<>(errorResponse, HttpStatus.NOT_FOUND);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponseDto> handleValidationExceptions(MethodArgumentNotValidException ex,
			WebRequest request) {
		List<ValidationError> validationErrors = new ArrayList<>();

		ex.getBindingResult().getAllErrors().forEach(error -> {
			String fieldName = ((FieldError) error).getField();
			String errorMessage = error.getDefaultMessage();
			validationErrors.add(new ValidationError(fieldName, errorMessage));
		});

		ErrorResponseDto errorResponse = ErrorResponseDto.builder().errorCode(ErrorCode.VALIDATION_ERROR)
				.errorMessage("Validation failed").source(request.getDescription(false))
				.details("One or more fields failed validation").validationErrors(validationErrors).build();

		return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponseDto> handleGlobalException(Exception ex, WebRequest request) {
		log.error("Uncaught error", ex);
		ErrorResponseDto errorResponse = ErrorResponseDto.builder().errorCode(ErrorCode.INTERNAL_SERVER_ERROR)
				.errorMessage("An unexpected error occurred").source(request.getDescription(false))
				.details(ex.getMessage()).build();

		return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
	}
}
