package com.bridge360.vacancy.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "vacancies")
public class Vacancy {
    public enum Status {
        OPEN, CLOSED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "company_id", nullable = false)
    private long companyId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String specialization;

    @Column(name = "required_experience", nullable = false)
    private int requiredExperience;

    @Column(name = "salary_min", nullable = false, precision = 14, scale = 2)
    private BigDecimal salaryMin;

    @Column(name = "salary_max", nullable = false, precision = 14, scale = 2)
    private BigDecimal salaryMax;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status = Status.OPEN;

    protected Vacancy() {}

    public Vacancy(long companyId, String title, String specialization, int requiredExperience,
                   BigDecimal salaryMin, BigDecimal salaryMax) {
        this.companyId = companyId;
        this.title = title;
        this.specialization = specialization;
        this.requiredExperience = requiredExperience;
        this.salaryMin = salaryMin;
        this.salaryMax = salaryMax;
    }

    public Long getId() { return id; }
    public long getCompanyId() { return companyId; }
    public String getTitle() { return title; }
    public String getSpecialization() { return specialization; }
    public int getRequiredExperience() { return requiredExperience; }
    public BigDecimal getSalaryMin() { return salaryMin; }
    public BigDecimal getSalaryMax() { return salaryMax; }
    public Status getStatus() { return status; }
}
