package com.campusfind.workshop.candidature.repository;

import com.campusfind.workshop.candidature.entity.CandidateApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<CandidateApplication, Long> {
    boolean existsByCandidateIdAndJobId(Long candidateId, Long jobId);

    List<CandidateApplication> findByCandidateId(Long candidateId);

    List<CandidateApplication> findByJobId(Long jobId);

    List<CandidateApplication> findByCandidateIdAndJobId(Long candidateId, Long jobId);
}
