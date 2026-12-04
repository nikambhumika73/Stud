package com.studenthelp.backend.eligibility;

import com.studenthelp.backend.job.JobPosting;
import com.studenthelp.backend.job.JobStatus;
import com.studenthelp.backend.student.StudentProfile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class EligibilityService {

    private static final DateTimeFormatter DATE_DISPLAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Autowired
    public EligibilityService(ObjectMapper objectMapper) {
        this(objectMapper, Clock.system(ZoneId.of("Asia/Kolkata")));
    }

    public EligibilityService(ObjectMapper objectMapper, Clock clock) {
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public EligibilityResult evaluate(JobPosting job, StudentProfile student) {
        LocalDate today = LocalDate.now(clock);
        boolean deadlinePassed = job.getDeadline() != null && today.isAfter(job.getDeadline());

        if (job.getStatus() != JobStatus.PUBLISHED || deadlinePassed) {
            String deadlineText = job.getDeadline() != null ? DATE_DISPLAY.format(job.getDeadline()) : "N/A";
            return new EligibilityResult(
                    false,
                    deadlinePassed && job.getStatus() == JobStatus.PUBLISHED ? "Expired" : "Closed",
                    deadlinePassed
                            ? "Deadline (" + deadlineText + ") has passed — opportunity is closed"
                            : "Opportunity is closed to new applications",
                    "error"
            );
        }

        if (student == null || !student.isVerified()) {
            return new EligibilityResult(
                    false,
                    "Unverified",
                    "Academic record awaiting Placement Office verification",
                    "warning"
            );
        }

        List<String> eligibleBranches = parseBranches(job.getEligibleBranchesJson());
        boolean branchAllowed = eligibleBranches.stream()
                .anyMatch(b -> b.equalsIgnoreCase("All Branches") || b.equalsIgnoreCase(student.getBranch()));
        if (!branchAllowed) {
            return new EligibilityResult(
                    false,
                    "Branch Unmet",
                    "Requires " + String.join(" or ", eligibleBranches) + " branch",
                    "error"
            );
        }

        BigDecimal studentCgpa = student.getCgpa() != null ? student.getCgpa() : BigDecimal.ZERO;
        BigDecimal minCgpa = job.getMinCgpa() != null ? job.getMinCgpa() : BigDecimal.ZERO;
        if (studentCgpa.compareTo(minCgpa) < 0) {
            return new EligibilityResult(
                    false,
                    "CGPA Unmet",
                    String.format(Locale.ENGLISH, "Requires minimum %.2f CGPA (yours: %.2f)", minCgpa, studentCgpa),
                    "error"
            );
        }

        if (student.getActiveBacklogs() > job.getMaxBacklogs()) {
            return new EligibilityResult(
                    false,
                    "Backlog Unmet",
                    "Allows max " + job.getMaxBacklogs() + " active backlogs",
                    "error"
            );
        }

        boolean closingSoon = job.getDeadline() != null && !job.getDeadline().isBefore(today)
                && !job.getDeadline().isAfter(today.plusDays(3));
        if (closingSoon) {
            return new EligibilityResult(
                    true,
                    "Closing Soon",
                    "Eligible • Deadline " + DATE_DISPLAY.format(job.getDeadline()),
                    "warning"
            );
        }

        return new EligibilityResult(true, "Eligible", "Meets all configured criteria", "success");
    }

    public boolean isDeadlinePassed(JobPosting job) {
        LocalDate today = LocalDate.now(clock);
        return job.getDeadline() != null && today.isAfter(job.getDeadline());
    }

    public boolean isClosingSoon(JobPosting job) {
        LocalDate today = LocalDate.now(clock);
        return job.getStatus() == JobStatus.PUBLISHED
                && job.getDeadline() != null
                && !job.getDeadline().isBefore(today)
                && !job.getDeadline().isAfter(today.plusDays(3));
    }

    public List<String> parseBranches(String json) {
        try {
            if (json == null || json.isBlank()) {
                return List.of("All Branches");
            }
            List<String> parsed = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            return parsed.isEmpty() ? List.of("All Branches") : parsed;
        } catch (Exception ex) {
            return List.of("All Branches");
        }
    }

    public record EligibilityResult(
            boolean eligible,
            String badgeLabel,
            String reason,
            String tone
    ) {
    }
}
