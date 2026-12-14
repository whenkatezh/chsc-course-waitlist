package com.schwab.courses.api;

import com.schwab.courses.service.ConflictException;
import com.schwab.courses.service.DomainException;
import com.schwab.courses.service.PrerequisiteNotMetException;
import com.schwab.courses.service.ResourceNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(PrerequisiteNotMetException.class)
	public ResponseEntity<ApiError> handlePrerequisite(PrerequisiteNotMetException exception) {
		return response(HttpStatus.UNPROCESSABLE_CONTENT, exception);
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException exception) {
		return response(HttpStatus.NOT_FOUND, exception);
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ApiError> handleConflict(ConflictException exception) {
		return response(HttpStatus.CONFLICT, exception);
	}

	@ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class,
			HandlerMethodValidationException.class, HttpMessageNotReadableException.class})
	public ResponseEntity<ApiError> handleInvalidRequest(Exception exception) {
		return ResponseEntity.badRequest().body(new ApiError("INVALID_REQUEST", "Request validation failed"));
	}

	private ResponseEntity<ApiError> response(HttpStatus status, DomainException exception) {
		return ResponseEntity.status(status).body(new ApiError(exception.getCode(), exception.getMessage()));
	}
}
