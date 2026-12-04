package com.studenthelp.backend.unit;

import com.studenthelp.backend.eligibility.EligibilityService;
import com.studenthelp.backend.job.JobPosting;
import com.studenthelp.backend.job.JobStatus;
import com.studenthelp.backend.student.StudentProfile;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EligibilityServiceTest {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-12-04T06:00:00Z"), IST);
    private final EligibilityService service = new EligibilityService(new ObjectMapper(), fixedClock);

    @Test
    void verifiedStudentMeetingAllCriteriaIsEligible() {
        JobPosting job = baseJob(LocalDate.of(2026, 12, 14), "[\"CSE\",\"ISE\"]", "7.50", 0);
        StudentProfile student = baseStudent(true, "CSE", "8.42", 0);

        EligibilityService.EligibilityResult result = service.evaluate(job, student);
        assertTrue(result.eligible());
        assertEquals("Eligible", result.badgeLabel());
    }

    @Test
    void closingWithinThreeDaysMarksClosingSoon() {
        JobPosting job = baseJob(LocalDate.of(2026, 12, 6), "[\"All Branches\"]", "7.00", 0);
        StudentProfile student = baseStudent(true, "ECE", "7.10", 0);

        EligibilityService.EligibilityResult result = service.evaluate(job, student);
        assertTrue(result.eligible());
        assertEquals("Closing Soon", result.badgeLabel());
    }

    @Test
    void unverifiedStudentIsIneligible() {
        JobPosting job = baseJob(LocalDate.of(2026, 12, 14), "[\"All Branches\"]", "7.00", 0);
        StudentProfile student = baseStudent(false, "CSE", "9.00", 0);

        EligibilityService.EligibilityResult result = service.evaluate(job, student);
        assertFalse(result.eligible());
        assertEquals("Unverified", result.badgeLabel());
    }

    @Test
    void branchMismatchIsIneligible() {
        JobPosting job = baseJob(LocalDate.of(2026, 12, 14), "[\"ECE\",\"EEE\"]", "7.00", 0);
        StudentProfile student = baseStudent(true, "CSE", "9.00", 0);

        EligibilityService.EligibilityResult result = service.evaluate(job, student);
        assertFalse(result.eligible());
        assertEquals("Branch Unmet", result.badgeLabel());
    }

    @Test
    void cgpaBelowMinimumIsIneligible() {
        JobPosting job = baseJob(LocalDate.of(2026, 12, 14), "[\"CSE\"]", "8.50", 0);
        StudentProfile student = baseStudent(true, "CSE", "8.42", 0);

        EligibilityService.EligibilityResult result = service.evaluate(job, student);
        assertFalse(result.eligible());
        assertEquals("CGPA Unmet", result.badgeLabel());
    }

    @Test
    void excessBacklogsIsIneligible() {
        JobPosting job = baseJob(LocalDate.of(2026, 12, 14), "[\"CSE\"]", "7.00", 0);
        StudentProfile student = baseStudent(true, "CSE", "8.42", 1);

        EligibilityService.EligibilityResult result = service.evaluate(job, student);
        assertFalse(result.eligible());
        assertEquals("Backlog Unmet", result.badgeLabel());
    }

    @Test
    void expiredDeadlineAndClosedJobAreIneligible() {
        JobPosting expiredJob = baseJob(LocalDate.of(2026, 12, 3), "[\"CSE\"]", "7.00", 0);
        StudentProfile student = baseStudent(true, "CSE", "8.42", 0);
        EligibilityService.EligibilityResult expiredRes = service.evaluate(expiredJob, student);
        assertFalse(expiredRes.eligible());
        assertEquals("Expired", expiredRes.badgeLabel());

        JobPosting closedJob = baseJob(LocalDate.of(2026, 12, 14), "[\"CSE\"]", "7.00", 0);
        closedJob.setStatus(JobStatus.CLOSED);
        EligibilityService.EligibilityResult closedRes = service.evaluate(closedJob, student);
        assertFalse(closedRes.eligible());
        assertEquals("Closed", closedRes.badgeLabel());
    }

    private JobPosting baseJob(LocalDate deadline, String branchesJson, String minCgpa, int maxBacklogs) {
        JobPosting job = new JobPosting();
        job.setId("job-1");
        job.setStatus(JobStatus.PUBLISHED);
        job.setDeadline(deadline);
        job.setEligibleBranchesJson(branchesJson);
        job.setMinCgpa(new BigDecimal(minCgpa));
        job.setMaxBacklogs(maxBacklogs);
        return job;
    }

    private StudentProfile baseStudent(boolean verified, String branch, String cgpa, int backlogs) {
        StudentProfile s = new StudentProfile();
        s.setId("stu-1");
        s.setVerified(verified);
        s.setBranch(branch);
        s.setCgpa(new BigDecimal(cgpa));
        s.setActiveBacklogs(backlogs);
        return s;
    }
}
