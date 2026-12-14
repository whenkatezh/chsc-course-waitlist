package com.schwab.courses;

import com.schwab.courses.api.DropResponse;
import com.schwab.courses.api.EnrollRequest;
import com.schwab.courses.api.EnrollmentResponse;
import com.schwab.courses.domain.CourseOffering;
import com.schwab.courses.domain.EnrollmentStatus;
import com.schwab.courses.domain.Learner;
import com.schwab.courses.domain.WaitlistEntry;
import com.schwab.courses.domain.WaitlistStatus;
import com.schwab.courses.repository.CourseOfferingRepository;
import com.schwab.courses.repository.EnrollmentRepository;
import com.schwab.courses.repository.LearnerRepository;
import com.schwab.courses.repository.WaitlistEntryRepository;
import com.schwab.courses.service.ConflictException;
import com.schwab.courses.service.EnrollmentService;
import com.schwab.courses.service.PrerequisiteNotMetException;
import com.schwab.courses.service.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EnrollmentServiceIntegrationTests {

	@Autowired
	private EnrollmentService enrollmentService;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CourseOfferingRepository offeringRepository;

	@Autowired
	private LearnerRepository learnerRepository;

	@Autowired
	private EnrollmentRepository enrollmentRepository;

	@Autowired
	private WaitlistEntryRepository waitlistRepository;

	private CourseOffering offering;

	@BeforeEach
	void setUp() {
		waitlistRepository.deleteAll();
		enrollmentRepository.deleteAll();
		offeringRepository.deleteAll();
		learnerRepository.deleteAll();
		offering = offeringRepository.save(new CourseOffering("COURSE-101", "BASE-100", 1));
	}

	@Test
	void enrollsWhenCapacityIsAvailableAndAcceptsCaseInsensitivePrerequisite() {
		EnrollmentResponse response = enroll("learner-1", "base-100");

		assertEquals("ENROLLED", response.status());
		assertEquals(1, offeringRepository.findById(offering.getId()).orElseThrow().getEnrolledCount());
		assertEquals(1, enrollmentRepository.countByOfferingAndStatus(
			offeringRepository.findById(offering.getId()).orElseThrow(), EnrollmentStatus.ENROLLED));
	}

	@Test
	void placesFullOfferingRequestsOnWaitlistAndDuplicateRequestsAreIdempotent() {
		enroll("learner-1", "BASE-100");

		assertEquals("WAITLISTED", enroll("learner-2", "BASE-100").status());
		assertEquals("ALREADY_WAITLISTED", enroll("learner-2", "BASE-100").status());
		assertEquals(1, waitlistRepository.findAllByOfferingAndStatusOrderByIdAsc(offering, WaitlistStatus.WAITING).size());
		assertEquals(1, offeringRepository.findById(offering.getId()).orElseThrow().getEnrolledCount());
		assertEquals("ALREADY_ENROLLED", enroll("learner-1", "BASE-100").status());
	}

	@Test
	void rejectsMissingPrerequisiteWithoutCreatingLearnerEnrollmentOrWaitlistEntry() {
		assertThrows(PrerequisiteNotMetException.class, () -> enroll("learner-1", "OTHER-100"));

		assertEquals(0, learnerRepository.count());
		assertEquals(0, enrollmentRepository.count());
		assertEquals(0, waitlistRepository.count());
	}

	@Test
	void apiReturns422AndDomainErrorCodeWhenPrerequisiteIsMissing() throws Exception {
		mockMvc.perform(post("/api/offerings/{offeringId}/enrollments", offering.getId())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"learnerId\":\"learner-1\",\"completedCourseCodes\":[]}"))
			.andExpect(status().isUnprocessableEntity())
			.andExpect(jsonPath("$.code").value("PREREQUISITE_NOT_MET"));

		assertEquals(0, enrollmentRepository.count());
		assertEquals(0, waitlistRepository.count());
	}

	@Test
	void promotesTheEarliestEligibleWaitlistedLearnerAndRetainsSkippedIneligibleLearners() {
		enroll("learner-1", "BASE-100");
		enroll("learner-2", "BASE-100");
		enroll("learner-3", "BASE-100");
		enroll("learner-4", "BASE-100");
		Learner firstWaiter = learnerRepository.findById("learner-2").orElseThrow();
		firstWaiter.setCompletedCourseCodes(List.of("OTHER-100"));
		learnerRepository.save(firstWaiter);

		DropResponse response = enrollmentService.drop(offering.getId(), "learner-1");

		assertEquals("learner-3", response.promotedLearnerId());
		assertEquals(1, offeringRepository.findById(offering.getId()).orElseThrow().getEnrolledCount());
		assertEquals(WaitlistStatus.WAITING,
			waitlistRepository.findByOfferingAndLearner(offering, firstWaiter).orElseThrow().getStatus());
		assertEquals(EnrollmentStatus.ENROLLED,
			enrollmentRepository.findByOfferingAndLearner(offering,
				learnerRepository.findById("learner-3").orElseThrow()).orElseThrow().getStatus());
		assertEquals(WaitlistStatus.WAITING, waitlistRepository.findByOfferingAndLearner(offering,
			learnerRepository.findById("learner-4").orElseThrow()).orElseThrow().getStatus());
	}

	@Test
	void leavesSeatOpenWhenAllWaitlistedLearnersAreIneligible() {
		enroll("learner-1", "BASE-100");
		enroll("learner-2", "BASE-100");
		Learner waiter = learnerRepository.findById("learner-2").orElseThrow();
		waiter.setCompletedCourseCodes(List.of());
		learnerRepository.save(waiter);

		DropResponse response = enrollmentService.drop(offering.getId(), "learner-1");

		assertEquals(null, response.promotedLearnerId());
		assertEquals(0, offeringRepository.findById(offering.getId()).orElseThrow().getEnrolledCount());
		assertEquals(WaitlistStatus.WAITING,
			waitlistRepository.findByOfferingAndLearner(offering, waiter).orElseThrow().getStatus());
	}

	@Test
	void invalidAndRepeatedDropsDoNotChangeCapacity() {
		enroll("learner-1", "BASE-100");
		enrollmentService.drop(offering.getId(), "learner-1");

		assertThrows(ConflictException.class, () -> enrollmentService.drop(offering.getId(), "learner-1"));
		assertThrows(ResourceNotFoundException.class, () -> enrollmentService.drop(offering.getId(), "unknown"));
		assertEquals(0, offeringRepository.findById(offering.getId()).orElseThrow().getEnrolledCount());
	}

	@Test
	void droppingWaitlistedLearnerDoesNotChangeCapacityOrPromoteAnyone() {
		enroll("learner-1", "BASE-100");
		enroll("learner-2", "BASE-100");

		DropResponse response = enrollmentService.drop(offering.getId(), "learner-2");

		assertEquals("WAITLIST_CANCELLED", response.status());
		assertEquals(1, offeringRepository.findById(offering.getId()).orElseThrow().getEnrolledCount());
		assertEquals(WaitlistStatus.CANCELLED, waitlistRepository.findByOfferingAndLearner(offering,
			learnerRepository.findById("learner-2").orElseThrow()).orElseThrow().getStatus());
	}

	@Test
	void rejoiningWaitlistGetsANewFifoPosition() {
		enroll("learner-1", "BASE-100");
		enroll("learner-2", "BASE-100");
		WaitlistEntry oldEntry = waitlistRepository.findByOfferingAndLearner(offering,
			learnerRepository.findById("learner-2").orElseThrow()).orElseThrow();
		enrollmentService.drop(offering.getId(), "learner-2");
		enroll("learner-3", "BASE-100");
		enroll("learner-2", "BASE-100");

		WaitlistEntry rejoinedEntry = waitlistRepository.findByOfferingAndLearner(offering,
			learnerRepository.findById("learner-2").orElseThrow()).orElseThrow();
		assertEquals("ALREADY_WAITLISTED", enroll("learner-2", "BASE-100").status());
		assertTrue(rejoinedEntry.getId() > oldEntry.getId());

		DropResponse response = enrollmentService.drop(offering.getId(), "learner-1");

		assertEquals("learner-3", response.promotedLearnerId());
	}

	@Test
	void concurrentEnrollmentsRespectCapacityAndCreateOneWaitlistEntry() throws Exception {
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);
		try {
			Future<EnrollmentResponse> first = executor.submit(() -> concurrentEnroll("learner-1", ready, start));
			Future<EnrollmentResponse> second = executor.submit(() -> concurrentEnroll("learner-2", ready, start));
			ready.await();
			start.countDown();

			List<String> statuses = List.of(first.get().status(), second.get().status());
			assertEquals(1, statuses.stream().filter("ENROLLED"::equals).count());
			assertEquals(1, statuses.stream().filter("WAITLISTED"::equals).count());
			assertEquals(1, offeringRepository.findById(offering.getId()).orElseThrow().getEnrolledCount());
			assertEquals(1, waitlistRepository.findAllByOfferingAndStatusOrderByIdAsc(offering, WaitlistStatus.WAITING).size());
		}
		finally {
			executor.shutdownNow();
		}
	}

	private EnrollmentResponse concurrentEnroll(String learnerId, CountDownLatch ready, CountDownLatch start) {
		ready.countDown();
		try {
			start.await();
			return enroll(learnerId, "BASE-100");
		}
		catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Concurrent test interrupted", exception);
		}
	}

	private EnrollmentResponse enroll(String learnerId, String... completedCodes) {
		return enrollmentService.enroll(offering.getId(), new EnrollRequest(learnerId, List.of(completedCodes)));
	}
}
