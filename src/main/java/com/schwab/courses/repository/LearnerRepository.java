package com.schwab.courses.repository;

import com.schwab.courses.domain.Learner;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LearnerRepository extends JpaRepository<Learner, String> {
}
