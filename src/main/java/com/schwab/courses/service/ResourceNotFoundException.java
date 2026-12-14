package com.schwab.courses.service;

public class ResourceNotFoundException extends DomainException {

	public ResourceNotFoundException(String message) {
		super("NOT_FOUND", message);
	}
}
