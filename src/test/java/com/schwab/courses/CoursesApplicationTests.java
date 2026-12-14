package com.schwab.courses;

import com.schwab.courses.domain.CourseOffering;
import com.schwab.courses.domain.EnrollmentStatus;
import com.schwab.courses.domain.WaitlistStatus;
import com.schwab.courses.repository.CourseOfferingRepository;
import com.schwab.courses.repository.EnrollmentRepository;
import com.schwab.courses.repository.LearnerRepository;
import com.schwab.courses.repository.WaitlistEntryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class CoursesApplicationTests {

	@Autowired
	private CourseOfferingRepository offeringRepository;

	@Autowired
	private LearnerRepository learnerRepository;

	@Autowired
	private EnrollmentRepository enrollmentRepository;

	@Autowired
	private WaitlistEntryRepository waitlistRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void sampleOfferingAndRelatedStatesAreLoadedAtStartup() {
		CourseOffering offering = offeringRepository.findById(1L).orElseThrow();

		assertEquals("CS-201", offering.getCourseCode());
		assertEquals(3, offering.getMaxCapacity());
		assertEquals(3, offering.getEnrolledCount());
		assertEquals(6, learnerRepository.count());
		assertEquals(3, enrollmentRepository.countByOfferingAndStatus(offering, EnrollmentStatus.ENROLLED));
		assertEquals(2, enrollmentRepository.countByOfferingAndStatus(offering, EnrollmentStatus.WAITLISTED));
		assertEquals(1, enrollmentRepository.countByOfferingAndStatus(offering, EnrollmentStatus.DROPPED));
		assertEquals(2, waitlistRepository.findAllByOfferingAndStatusOrderByIdAsc(offering, WaitlistStatus.WAITING).size());
		assertEquals(1, waitlistRepository.findAllByOfferingAndStatusOrderByIdAsc(offering, WaitlistStatus.PROMOTED).size());
		assertEquals(1, waitlistRepository.findAllByOfferingAndStatusOrderByIdAsc(offering, WaitlistStatus.CANCELLED).size());

		CourseOffering secondOffering = offeringRepository.saveAndFlush(new CourseOffering("CS-202", null, 10));
		assertNotNull(secondOffering.getId());
		assertEquals(2L, secondOffering.getId());
	}
}
