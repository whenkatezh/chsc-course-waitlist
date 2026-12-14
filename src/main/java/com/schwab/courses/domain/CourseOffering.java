package com.schwab.courses.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "course_offerings")
public class CourseOffering {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Column(nullable = false, unique = true, length = 100)
	private String courseCode;

	@Column(length = 100)
	private String prerequisiteCourseCode;

	@Min(1)
	@Column(nullable = false)
	private int maxCapacity;

	@Min(0)
	@Column(nullable = false)
	private int enrolledCount;

	protected CourseOffering() {
	}

	public CourseOffering(String courseCode, String prerequisiteCourseCode, int maxCapacity) {
		this.courseCode = CourseCodes.normalize(courseCode);
		this.prerequisiteCourseCode = normalizeOptional(prerequisiteCourseCode);
		if (maxCapacity < 1) {
			throw new IllegalArgumentException("Maximum capacity must be at least 1");
		}
		this.maxCapacity = maxCapacity;
		this.enrolledCount = 0;
	}

	public Long getId() {
		return id;
	}

	public String getCourseCode() {
		return courseCode;
	}

	public String getPrerequisiteCourseCode() {
		return prerequisiteCourseCode;
	}

	public int getMaxCapacity() {
		return maxCapacity;
	}

	public int getEnrolledCount() {
		return enrolledCount;
	}

	public void incrementEnrolledCount() {
		if (enrolledCount >= maxCapacity) {
			throw new IllegalStateException("Offering capacity would be exceeded");
		}
		enrolledCount++;
	}

	public void decrementEnrolledCount() {
		if (enrolledCount <= 0) {
			throw new IllegalStateException("Offering enrollment count cannot be negative");
		}
		enrolledCount--;
	}

	private static String normalizeOptional(String courseCode) {
		String normalized = CourseCodes.normalize(courseCode);
		return normalized == null || normalized.isBlank() ? null : normalized;
	}
}
