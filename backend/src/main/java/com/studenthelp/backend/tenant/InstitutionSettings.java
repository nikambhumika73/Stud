package com.studenthelp.backend.tenant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "institution_settings")
public class InstitutionSettings {

    @Id
    @Column(name = "institution_id", length = 36)
    private String institutionId;

    @Column(name = "institution_name", nullable = false, length = 200)
    private String institutionName;

    @Column(name = "plan_tier", nullable = false, length = 40)
    private String planTier = "Standard Campus";

    @Column(name = "lock_verified_academics", nullable = false)
    private boolean lockVerifiedAcademics = true;

    @Column(name = "allow_application_withdrawal", nullable = false)
    private boolean allowApplicationWithdrawal = true;

    @Column(name = "session_timeout_minutes", nullable = false)
    private int sessionTimeoutMinutes = 15;

    @Column(name = "placement_denominator_rule", nullable = false, length = 255)
    private String placementDenominatorRule = "Verified Placed Students / Verified Eligible Cohort";

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public String getInstitutionId() {
        return institutionId;
    }

    public void setInstitutionId(String institutionId) {
        this.institutionId = institutionId;
    }

    public String getInstitutionName() {
        return institutionName;
    }

    public void setInstitutionName(String institutionName) {
        this.institutionName = institutionName;
    }

    public String getPlanTier() {
        return planTier;
    }

    public void setPlanTier(String planTier) {
        this.planTier = planTier;
    }

    public boolean isLockVerifiedAcademics() {
        return lockVerifiedAcademics;
    }

    public void setLockVerifiedAcademics(boolean lockVerifiedAcademics) {
        this.lockVerifiedAcademics = lockVerifiedAcademics;
    }

    public boolean isAllowApplicationWithdrawal() {
        return allowApplicationWithdrawal;
    }

    public void setAllowApplicationWithdrawal(boolean allowApplicationWithdrawal) {
        this.allowApplicationWithdrawal = allowApplicationWithdrawal;
    }

    public int getSessionTimeoutMinutes() {
        return sessionTimeoutMinutes;
    }

    public void setSessionTimeoutMinutes(int sessionTimeoutMinutes) {
        this.sessionTimeoutMinutes = sessionTimeoutMinutes;
    }

    public String getPlacementDenominatorRule() {
        return placementDenominatorRule;
    }

    public void setPlacementDenominatorRule(String placementDenominatorRule) {
        this.placementDenominatorRule = placementDenominatorRule;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
