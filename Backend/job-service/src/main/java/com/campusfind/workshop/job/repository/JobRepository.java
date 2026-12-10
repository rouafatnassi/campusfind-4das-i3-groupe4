package com.campusfind.workshop.job.repository;

import com.campusfind.workshop.job.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobRepository extends JpaRepository<Job, Long> {
}
