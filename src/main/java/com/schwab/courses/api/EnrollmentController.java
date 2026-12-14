package com.schwab.courses.api;

import com.schwab.courses.service.EnrollmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/offerings/{offeringId}")
public class EnrollmentController {

	private final EnrollmentService enrollmentService;

	public EnrollmentController(EnrollmentService enrollmentService) {
		this.enrollmentService = enrollmentService;
	}

	@PostMapping("/enrollments")
	public EnrollmentResponse enroll(@PathVariable @Positive Long offeringId, @Valid @RequestBody EnrollRequest request) {
		return enrollmentService.enroll(offeringId, request);
	}

	@DeleteMapping("/enrollments/{learnerId}")
	public DropResponse drop(@PathVariable @Positive Long offeringId, @PathVariable @NotBlank String learnerId) {
		return enrollmentService.drop(offeringId, learnerId);
	}
}
