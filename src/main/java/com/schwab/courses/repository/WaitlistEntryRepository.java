package com.schwab.courses.repository;

import com.schwab.courses.domain.CourseOffering;
import com.schwab.courses.domain.Learner;
import com.schwab.courses.domain.WaitlistEntry;
import com.schwab.courses.domain.WaitlistStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WaitlistEntryRepository extends JpaRepository<WaitlistEntry, Long> {

	Optional<WaitlistEntry> findByOfferingAndLearner(CourseOffering offering, Learner learner);

	List<WaitlistEntry> findAllByOfferingAndStatusOrderByIdAsc(CourseOffering offering, WaitlistStatus status);
}
