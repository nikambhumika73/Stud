package com.studenthelp.backend.placement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "placement_records",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_placement_tenant_student_job",
                columnNames = {"institution_id", "student_id", "job_id"}
        ),
        indexes = @Index(name = "idx_placement_tenant_cycle", columnList = "institution_id,cycle_name")
)
public class PlacementRecord {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "institution_id", nullable = false, length = 36)
    private String institutionId;

    @Column(name = "cycle_name", nullable = false, length = 30)
    private String cycleName;

    @Column(name = "student_id", nullable = false, length = 36)
    private String studentId;

    @Column(name = "student_name", nullable = false, length = 150)
    private String studentName;

    @Column(nullable = false, length = 30)
    private String branch;

    @Column(name = "company_id", nullable = false, length = 36)
    private String companyId;

    @Column(name = "company_name", nullable = false, length = 180)
    private String companyName;

    @Column(name = "job_id", nullable = false, length = 36)
    private String jobId;

    @Column(name = "job_title", nullable = false, length = 180)
    private String jobTitle;

    @Column(name = "package_lpa", precision = 8, scale = 2)
    private BigDecimal packageLpa;

    @Column(nullable = false, length = 60)
    private String outcome = "Placed (Verified)";

    @Column(name = "verified_by", nullable = false, length = 150)
    private String verifiedBy;

    @Column(name = "verified_at", nullable = false)
    private Instant verifiedAt = Instant.now();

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

    public String getCycleName() {
        return cycleName;
    }

    public void setCycleName(String cycleName) {
        this.cycleName = cycleName;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getBranch() {
        return branch;
    }

    public void setBranch(String branch) {
        this.branch = branch;
    }

    public String getCompanyId() {
        return companyId;
    }

    public void setCompanyId(String companyId) {
        this.companyId = companyId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public BigDecimal getPackageLpa() {
        return packageLpa;
    }

    public void setPackageLpa(BigDecimal packageLpa) {
        this.packageLpa = packageLpa;
    }

    public String getOutcome() {
        return outcome;
    }

    public void setOutcome(String outcome) {
        this.outcome = outcome;
    }

    public String getVerifiedBy() {
        return verifiedBy;
    }

    public void setVerifiedBy(String verifiedBy) {
        this.verifiedBy = verifiedBy;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(Instant verifiedAt) {
        this.verifiedAt = verifiedAt;
    }
}
