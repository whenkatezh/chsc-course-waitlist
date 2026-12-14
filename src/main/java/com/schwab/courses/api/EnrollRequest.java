package com.schwab.courses.api;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record EnrollRequest(
	@NotBlank String learnerId,
	List<@NotBlank String> completedCourseCodes
) {
}
