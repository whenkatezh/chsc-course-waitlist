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
@Table(name = "waitlist_entries", uniqueConstraints = @UniqueConstraint(
	name = "uk_waitlist_offering_learner", columnNames = {"offering_id", "learner_id"}))
public class WaitlistEntry {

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
	private WaitlistStatus status;

	protected WaitlistEntry() {
	}

	public WaitlistEntry(CourseOffering offering, Learner learner) {
		this.offering = offering;
		this.learner = learner;
		this.status = WaitlistStatus.WAITING;
	}

	public Long getId() {
		return id;
	}

	public Learner getLearner() {
		return learner;
	}

	public WaitlistStatus getStatus() {
		return status;
	}

	public void markPromoted() {
		this.status = WaitlistStatus.PROMOTED;
	}

	public void markCancelled() {
		this.status = WaitlistStatus.CANCELLED;
	}
}
