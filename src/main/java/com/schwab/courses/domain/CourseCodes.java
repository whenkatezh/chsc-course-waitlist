package com.schwab.courses.domain;

import java.util.Locale;

public final class CourseCodes {

	private CourseCodes() {
	}

	public static String normalize(String courseCode) {
		return courseCode == null ? null : courseCode.trim().toUpperCase(Locale.ROOT);
	}
}
