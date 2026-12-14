package com.schwab.courses.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "enrollments", uniqueConstraints = @UniqueConstraint(
	name = "uk_enrollment_offering_learner", columnNames = {"offering_id", "learner_id"}))
public class Enrollment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "offering_id", nullable = false)
	private CourseOffering offering;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "learner_id", nullable = false)
	private Learner learner;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private EnrollmentStatus status;

	protected Enrollment() {
	}

	public Enrollment(CourseOffering offering, Learner learner) {
		this.offering = offering;
		this.learner = learner;
		this.status = EnrollmentStatus.ENROLLED;
	}

	public EnrollmentStatus getStatus() {
		return status;
	}

	public void markDropped() {
		this.status = EnrollmentStatus.DROPPED;
	}

	public void markWaitlisted() {
		this.status = EnrollmentStatus.WAITLISTED;
	}

	public void markEnrolled() {
		this.status = EnrollmentStatus.ENROLLED;
	}
}
