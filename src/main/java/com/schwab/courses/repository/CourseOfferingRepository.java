package com.schwab.courses.repository;

import com.schwab.courses.domain.CourseOffering;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CourseOfferingRepository extends JpaRepository<CourseOffering, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select offering from CourseOffering offering where offering.id = :id")
	Optional<CourseOffering> findByIdForUpdate(@Param("id") Long id);
}
