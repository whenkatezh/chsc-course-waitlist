package com.schwab.courses.service;

public class PrerequisiteNotMetException extends DomainException {

	public PrerequisiteNotMetException(String prerequisiteCourseCode) {
		super("PREREQUISITE_NOT_MET", "Completion of prerequisite course " + prerequisiteCourseCode + " is required");
	}
}
