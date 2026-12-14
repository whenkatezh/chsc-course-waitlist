package com.schwab.courses.service;

import com.schwab.courses.api.DropResponse;
import com.schwab.courses.api.EnrollRequest;
import com.schwab.courses.api.EnrollmentResponse;
import com.schwab.courses.domain.CourseOffering;
import com.schwab.courses.domain.Enrollment;
import com.schwab.courses.domain.EnrollmentStatus;
import com.schwab.courses.domain.Learner;
import com.schwab.courses.domain.WaitlistEntry;
import com.schwab.courses.domain.WaitlistStatus;
import com.schwab.courses.repository.CourseOfferingRepository;
import com.schwab.courses.repository.EnrollmentRepository;
import com.schwab.courses.repository.LearnerRepository;
import com.schwab.courses.repository.WaitlistEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class EnrollmentService {

	private final CourseOfferingRepository offeringRepository;
	private final LearnerRepository learnerRepository;
	private final EnrollmentRepository enrollmentRepository;
	private final WaitlistEntryRepository waitlistRepository;

	public EnrollmentService(CourseOfferingRepository offeringRepository, LearnerRepository learnerRepository,
			EnrollmentRepository enrollmentRepository, WaitlistEntryRepository waitlistRepository) {
		this.offeringRepository = offeringRepository;
		this.learnerRepository = learnerRepository;
		this.enrollmentRepository = enrollmentRepository;
		this.waitlistRepository = waitlistRepository;
	}

	@Transactional
	public EnrollmentResponse enroll(Long offeringId, EnrollRequest request) {
		CourseOffering offering = lockOffering(offeringId);
		assertCountInvariant(offering);

		String learnerId = request.learnerId().trim();
		Optional<Learner> existingLearner = learnerRepository.findById(learnerId);
		Optional<Enrollment> existingEnrollment = existingLearner
			.flatMap(learner -> enrollmentRepository.findByOfferingAndLearner(offering, learner));
		Optional<WaitlistEntry> existingWaitlist = existingLearner
			.flatMap(learner -> waitlistRepository.findByOfferingAndLearner(offering, learner));
		boolean enrollmentIsWaitlisted = existingEnrollment.isPresent()
			&& existingEnrollment.get().getStatus() == EnrollmentStatus.WAITLISTED;
		boolean hasActiveWaitlistEntry = existingWaitlist.isPresent()
			&& existingWaitlist.get().getStatus() == WaitlistStatus.WAITING;
		if (enrollmentIsWaitlisted != hasActiveWaitlistEntry) {
			throw new IllegalStateException("Learner enrollment and waitlist state are inconsistent");
		}
		if (existingEnrollment.isPresent() && existingEnrollment.get().getStatus() == EnrollmentStatus.ENROLLED) {
			return new EnrollmentResponse(learnerId, "ALREADY_ENROLLED", "Learner is already enrolled");
		}
		if (enrollmentIsWaitlisted) {
			return new EnrollmentResponse(learnerId, "ALREADY_WAITLISTED", "Learner is already waitlisted");
		}

		Learner learner = existingLearner.orElseGet(() -> new Learner(learnerId, request.completedCourseCodes()));
		learner.setCompletedCourseCodes(request.completedCourseCodes());
		Learner savedLearner = learnerRepository.save(learner);
		if (!savedLearner.hasCompleted(offering.getPrerequisiteCourseCode())) {
			throw new PrerequisiteNotMetException(offering.getPrerequisiteCourseCode());
		}

		if (offering.getEnrolledCount() < offering.getMaxCapacity()) {
			Enrollment enrollment = existingEnrollment.orElseGet(() -> new Enrollment(offering, savedLearner));
			enrollment.markEnrolled();
			enrollmentRepository.save(enrollment);
			offering.incrementEnrolledCount();
			assertCountInvariant(offering);
			return new EnrollmentResponse(learnerId, "ENROLLED", "Enrollment confirmed");
		}

		Enrollment enrollment = existingEnrollment.orElseGet(() -> new Enrollment(offering, savedLearner));
		enrollment.markWaitlisted();
		enrollmentRepository.save(enrollment);
		if (existingWaitlist.isPresent()) {
			waitlistRepository.delete(existingWaitlist.get());
			waitlistRepository.flush();
		}
		WaitlistEntry entry = new WaitlistEntry(offering, savedLearner);
		waitlistRepository.save(entry);
		return new EnrollmentResponse(learnerId, "WAITLISTED", "Offering is full; learner added to waitlist");
	}

	@Transactional
	public DropResponse drop(Long offeringId, String learnerId) {
		CourseOffering offering = lockOffering(offeringId);
		assertCountInvariant(offering);
		Learner learner = learnerRepository.findById(learnerId)
			.orElseThrow(() -> new ResourceNotFoundException("Learner " + learnerId + " was not found"));

		Optional<Enrollment> enrollment = enrollmentRepository.findByOfferingAndLearner(offering, learner);
		Optional<WaitlistEntry> waitlistEntry = waitlistRepository.findByOfferingAndLearner(offering, learner);
		boolean enrollmentIsWaitlisted = enrollment.isPresent()
			&& enrollment.get().getStatus() == EnrollmentStatus.WAITLISTED;
		boolean hasActiveWaitlistEntry = waitlistEntry.isPresent()
			&& waitlistEntry.get().getStatus() == WaitlistStatus.WAITING;
		if (enrollmentIsWaitlisted != hasActiveWaitlistEntry) {
			throw new IllegalStateException("Learner enrollment and waitlist state are inconsistent");
		}

		if (enrollment.isPresent() && enrollment.get().getStatus() == EnrollmentStatus.ENROLLED) {
			enrollment.get().markDropped();
			offering.decrementEnrolledCount();

			String promotedLearnerId = promoteFirstEligible(offering);
			assertCountInvariant(offering);
			return new DropResponse(learnerId, "DROPPED", promotedLearnerId,
				promotedLearnerId == null ? "Enrollment dropped; seat is open" : "Enrollment dropped and waitlist learner promoted");
		}

		if (enrollment.isPresent() && enrollment.get().getStatus() == EnrollmentStatus.WAITLISTED) {
			waitlistEntry.get().markCancelled();
			enrollment.get().markDropped();
			return new DropResponse(learnerId, "WAITLIST_CANCELLED", null, "Waitlist entry cancelled");
		}
		if (enrollment.isPresent() || waitlistEntry.isPresent()) {
			throw new ConflictException("ALREADY_DROPPED", "Learner has no active enrollment or waitlist entry");
		}
		throw new ResourceNotFoundException("Learner has no enrollment or waitlist entry for this offering");
	}

	private String promoteFirstEligible(CourseOffering offering) {
		for (WaitlistEntry entry : waitlistRepository
				.findAllByOfferingAndStatusOrderByIdAsc(offering, WaitlistStatus.WAITING)) {
			Learner candidate = entry.getLearner();
			if (!candidate.hasCompleted(offering.getPrerequisiteCourseCode())) {
				continue;
			}

			Enrollment enrollment = enrollmentRepository.findByOfferingAndLearner(offering, candidate)
				.orElseThrow(() -> new IllegalStateException("Waitlisted learner has no enrollment state"));
			if (enrollment.getStatus() != EnrollmentStatus.WAITLISTED) {
				throw new IllegalStateException("Waitlisted learner enrollment state is inconsistent");
			}
			enrollment.markEnrolled();
			enrollmentRepository.save(enrollment);
			entry.markPromoted();
			offering.incrementEnrolledCount();
			return candidate.getLearnerId();
		}
		return null;
	}

	private CourseOffering lockOffering(Long offeringId) {
		return offeringRepository.findByIdForUpdate(offeringId)
			.orElseThrow(() -> new ResourceNotFoundException("Course offering " + offeringId + " was not found"));
	}

	private void assertCountInvariant(CourseOffering offering) {
		long activeEnrollments = enrollmentRepository.countByOfferingAndStatus(offering, EnrollmentStatus.ENROLLED);
		if (activeEnrollments != offering.getEnrolledCount()
				|| offering.getEnrolledCount() < 0
				|| offering.getEnrolledCount() > offering.getMaxCapacity()) {
			throw new IllegalStateException("Offering enrollment count is inconsistent with active enrollments");
		}
	}
}
