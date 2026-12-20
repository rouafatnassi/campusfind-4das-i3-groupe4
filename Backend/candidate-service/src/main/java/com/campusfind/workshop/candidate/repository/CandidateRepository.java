package com.campusfind.workshop.candidate.repository;

import com.campusfind.workshop.candidate.entity.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {
}
