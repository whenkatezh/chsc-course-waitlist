package com.schwab.courses.service;

public class ConflictException extends DomainException {

	public ConflictException(String code, String message) {
		super(code, message);
	}
}
