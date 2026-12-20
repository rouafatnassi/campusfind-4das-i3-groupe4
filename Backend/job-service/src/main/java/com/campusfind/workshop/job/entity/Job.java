package com.campusfind.workshop.job.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "jobs")
public class Job {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String description;
    private boolean available;
    private LocalDate date;

    protected Job() {
    }

    public Job(String name, String description, boolean available, LocalDate date) {
        this.name = name;
        this.description = description;
        this.available = available;
        this.date = date;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public boolean isAvailable() {
        return available;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
