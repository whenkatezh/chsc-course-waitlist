package com.schwab.courses.repository;

import com.schwab.courses.domain.CourseOffering;
import com.schwab.courses.domain.Enrollment;
import com.schwab.courses.domain.EnrollmentStatus;
import com.schwab.courses.domain.Learner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

	Optional<Enrollment> findByOfferingAndLearner(CourseOffering offering, Learner learner);

	long countByOfferingAndStatus(CourseOffering offering, EnrollmentStatus status);
}
