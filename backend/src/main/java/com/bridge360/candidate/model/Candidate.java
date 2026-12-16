package com.bridge360.candidate.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "candidates")
public class Candidate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column
    private String email;

    @Column(nullable = false)
    private String specialization;

    @Column(name = "experience_years", nullable = false)
    private int experienceYears;

    @Column(name = "expected_salary", nullable = false, precision = 14, scale = 2)
    private BigDecimal expectedSalary;

    protected Candidate() {}

    public Candidate(String fullName, String email, String specialization, int experienceYears,
                     BigDecimal expectedSalary) {
        this.fullName = fullName;
        this.email = email;
        this.specialization = specialization;
        this.experienceYears = experienceYears;
        this.expectedSalary = expectedSalary;
    }

    public Candidate(Long id, String fullName, String email, String specialization, int experienceYears,
                     BigDecimal expectedSalary) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.specialization = specialization;
        this.experienceYears = experienceYears;
        this.expectedSalary = expectedSalary;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getSpecialization() { return specialization; }
    public int getExperienceYears() { return experienceYears; }
    public BigDecimal getExpectedSalary() { return expectedSalary; }
}