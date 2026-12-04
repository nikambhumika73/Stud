package com.studenthelp.backend.company;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(
        name = "companies",
        indexes = @Index(name = "idx_company_tenant_status", columnList = "institution_id,approval_status")
)
public class Company {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "institution_id", nullable = false, length = 36)
    private String institutionId;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(name = "short_code", nullable = false, length = 10)
    private String shortCode;

    @Column(nullable = false, length = 180)
    private String industry;

    @Column(nullable = false, length = 180)
    private String headquarters;

    @Column(name = "primary_recruiter", nullable = false, length = 150)
    private String primaryRecruiter;

    @Column(name = "recruiter_email", nullable = false, length = 180)
    private String recruiterEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, length = 20)
    private CompanyApprovalStatus approvalStatus = CompanyApprovalStatus.PENDING;

    @Column(name = "approval_note", nullable = false, length = 255)
    private String approvalNote = "Awaiting administrator verification";

    @Column(name = "decided_by", length = 150)
    private String decidedBy;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getInstitutionId() {
        return institutionId;
    }

    public void setInstitutionId(String institutionId) {
        this.institutionId = institutionId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    public String getHeadquarters() {
        return headquarters;
    }

    public void setHeadquarters(String headquarters) {
        this.headquarters = headquarters;
    }

    public String getPrimaryRecruiter() {
        return primaryRecruiter;
    }

    public void setPrimaryRecruiter(String primaryRecruiter) {
        this.primaryRecruiter = primaryRecruiter;
    }

    public String getRecruiterEmail() {
        return recruiterEmail;
    }

    public void setRecruiterEmail(String recruiterEmail) {
        this.recruiterEmail = recruiterEmail;
    }

    public CompanyApprovalStatus getApprovalStatus() {
        return approvalStatus;
    }

    public void setApprovalStatus(CompanyApprovalStatus approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public String getApprovalNote() {
        return approvalNote;
    }

    public void setApprovalNote(String approvalNote) {
        this.approvalNote = approvalNote;
    }

    public String getDecidedBy() {
        return decidedBy;
    }

    public void setDecidedBy(String decidedBy) {
        this.decidedBy = decidedBy;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
