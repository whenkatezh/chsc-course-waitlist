package com.schwab.courses.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "learners")
public class Learner {

	@Id
	@NotBlank
	@Column(nullable = false, length = 100)
	private String learnerId;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "learner_completed_courses", joinColumns = @JoinColumn(name = "learner_id"))
	@Column(name = "course_code", nullable = false, length = 100)
	private Set<String> completedCourseCodes = new LinkedHashSet<>();

	protected Learner() {
	}

	public Learner(String learnerId, Collection<String> completedCourseCodes) {
		if (learnerId == null || learnerId.isBlank()) {
			throw new IllegalArgumentException("Learner ID must not be blank");
		}
		this.learnerId = learnerId.trim();
		setCompletedCourseCodes(completedCourseCodes);
	}

	public String getLearnerId() {
		return learnerId;
	}

	public Set<String> getCompletedCourseCodes() {
		return Set.copyOf(completedCourseCodes);
	}

	public void setCompletedCourseCodes(Collection<String> courseCodes) {
		this.completedCourseCodes = courseCodes == null
			? new LinkedHashSet<>()
			: courseCodes.stream()
				.filter(code -> code != null && !code.isBlank())
				.map(CourseCodes::normalize)
				.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	public boolean hasCompleted(String courseCode) {
		return courseCode == null || courseCode.isBlank()
			|| completedCourseCodes.contains(CourseCodes.normalize(courseCode));
	}
}
