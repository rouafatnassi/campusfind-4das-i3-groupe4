package com.campusfind.workshop.job.dto;

import com.campusfind.workshop.job.entity.Job;

import java.time.LocalDate;

public record JobResponse(Long id, String name, String description, boolean available, LocalDate date) {
    public static JobResponse from(Job job) {
        return new JobResponse(job.getId(), job.getName(), job.getDescription(), job.isAvailable(), job.getDate());
    }
}
