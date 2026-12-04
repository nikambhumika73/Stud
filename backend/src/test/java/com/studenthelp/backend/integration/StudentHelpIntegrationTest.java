package com.studenthelp.backend.integration;

import com.studenthelp.backend.company.Company;
import com.studenthelp.backend.company.CompanyApprovalStatus;
import com.studenthelp.backend.company.CompanyRepository;
import com.studenthelp.backend.iam.AppUser;
import com.studenthelp.backend.iam.AppUserRepository;
import com.studenthelp.backend.iam.UserRole;
import com.studenthelp.backend.job.JobPosting;
import com.studenthelp.backend.job.JobPostingRepository;
import com.studenthelp.backend.job.JobStatus;
import com.studenthelp.backend.notification.OutboxRelayJob;
import com.studenthelp.backend.student.StudentProfile;
import com.studenthelp.backend.student.StudentProfileRepository;
import com.studenthelp.backend.tenant.PlacementCycle;
import com.studenthelp.backend.tenant.PlacementCycleRepository;
import com.studenthelp.backend.tenant.TenantContext;
import com.studenthelp.backend.tenant.TenantService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudentHelpIntegrationTest {

    private static final String TENANT = TenantContext.DEFAULT_TENANT_ID;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TenantService tenantService;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private StudentProfileRepository studentRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private JobPostingRepository jobRepository;

    @Autowired
    private PlacementCycleRepository cycleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private OutboxRelayJob outboxRelayJob;

    private String studentToken;
    private String officerToken;
    private String adminToken;
    private String approvedRecruiterToken;
    private String pendingRecruiterToken;

    @BeforeEach
    void setupFixtures() throws Exception {
        tenantService.ensureDefaultTenant(TENANT, "R.V. Institute of Technology", "rvit");

        if (cycleRepository.findByInstitutionIdAndCycleName(TENANT, "2026–27").isEmpty()) {
            PlacementCycle c1 = new PlacementCycle();
            c1.setId("cyc-2627");
            c1.setInstitutionId(TENANT);
            c1.setCycleName("2026–27");
            c1.setEligibleStudents(100);
            c1.setStatus("ACTIVE");
            cycleRepository.save(c1);

            PlacementCycle c2 = new PlacementCycle();
            c2.setId("cyc-2728");
            c2.setInstitutionId(TENANT);
            c2.setCycleName("2027–28");
            c2.setEligibleStudents(0);
            c2.setStatus("CONFIGURED");
            cycleRepository.save(c2);
        }

        if (companyRepository.findByInstitutionIdAndId(TENANT, "comp-kinetix").isEmpty()) {
            Company approved = new Company();
            approved.setId("comp-kinetix");
            approved.setInstitutionId(TENANT);
            approved.setName("Kinetix Systems Pvt. Ltd.");
            approved.setShortCode("KX");
            approved.setIndustry("Cloud");
            approved.setHeadquarters("Bengaluru");
            approved.setPrimaryRecruiter("Meera Krishnan");
            approved.setRecruiterEmail("talent@kinetixsystems.com");
            approved.setApprovalStatus(CompanyApprovalStatus.APPROVED);
            companyRepository.save(approved);

            Company pending = new Company();
            pending.setId("comp-helios");
            pending.setInstitutionId(TENANT);
            pending.setName("Helios Robotics India");
            pending.setShortCode("HR");
            pending.setIndustry("Robotics");
            pending.setHeadquarters("Bengaluru");
            pending.setPrimaryRecruiter("Vikram Rao");
            pending.setRecruiterEmail("hr@heliosrobotics.in");
            pending.setApprovalStatus(CompanyApprovalStatus.PENDING);
            companyRepository.save(pending);
        }

        String hash = passwordEncoder.encode("Secret@2026");
        ensureUser("usr-stu-1", "Ananya Nair", "ananya.nair@college.edu", hash, UserRole.STUDENT, null, "1RV23CS042");
        ensureUser("usr-off-1", "Dr. Rajesh Mehta", "r.mehta@placement.college.edu", hash, UserRole.OFFICER, null, null);
        ensureUser("usr-adm-1", "System Admin", "sysadmin@college.edu", hash, UserRole.ADMIN, null, null);
        ensureUser("usr-rec-1", "Meera Krishnan", "talent@kinetixsystems.com", hash, UserRole.RECRUITER, "comp-kinetix", null);
        ensureUser("usr-rec-2", "Vikram Rao", "hr@heliosrobotics.in", hash, UserRole.RECRUITER, "comp-helios", null);

        if (studentRepository.findByInstitutionIdAndId(TENANT, "stu-ananya").isEmpty()) {
            StudentProfile s = new StudentProfile();
            s.setId("stu-ananya");
            s.setInstitutionId(TENANT);
            s.setUserId("usr-stu-1");
            s.setRollNo("1RV23CS042");
            s.setFullName("Ananya Nair");
            s.setEmail("ananya.nair@college.edu");
            s.setBranch("CSE");
            s.setCgpa(new BigDecimal("8.42"));
            s.setActiveBacklogs(0);
            s.setVerified(true);
            s.setVerifiedBy("Dr. Rajesh Mehta");
            studentRepository.save(s);
        }

        if (jobRepository.findByInstitutionIdAndId(TENANT, "job-kinetix-swe").isEmpty()) {
            JobPosting eligibleJob = new JobPosting();
            eligibleJob.setId("job-kinetix-swe");
            eligibleJob.setInstitutionId(TENANT);
            eligibleJob.setCompanyId("comp-kinetix");
            eligibleJob.setCompanyName("Kinetix Systems");
            eligibleJob.setCompanyCode("KX");
            eligibleJob.setTitle("Software Engineer");
            eligibleJob.setLocation("Bengaluru");
            eligibleJob.setPackageLpa(new BigDecimal("12.50"));
            eligibleJob.setMinCgpa(new BigDecimal("7.50"));
            eligibleJob.setMaxBacklogs(0);
            eligibleJob.setEligibleBranchesJson("[\"CSE\",\"ISE\"]");
            eligibleJob.setDeadline(LocalDate.now().plusDays(10));
            eligibleJob.setStatus(JobStatus.PUBLISHED);
            eligibleJob.setDescription("Backend engineer role.");
            eligibleJob.setCycleName("2026–27");
            jobRepository.save(eligibleJob);

            JobPosting highCgpaJob = new JobPosting();
            highCgpaJob.setId("job-kinetix-arch");
            highCgpaJob.setInstitutionId(TENANT);
            highCgpaJob.setCompanyId("comp-kinetix");
            highCgpaJob.setCompanyName("Kinetix Systems");
            highCgpaJob.setCompanyCode("KX");
            highCgpaJob.setTitle("Principal Intern");
            highCgpaJob.setLocation("Bengaluru");
            highCgpaJob.setPackageLpa(new BigDecimal("18.00"));
            highCgpaJob.setMinCgpa(new BigDecimal("9.50"));
            highCgpaJob.setMaxBacklogs(0);
            highCgpaJob.setEligibleBranchesJson("[\"CSE\"]");
            highCgpaJob.setDeadline(LocalDate.now().plusDays(10));
            highCgpaJob.setStatus(JobStatus.PUBLISHED);
            highCgpaJob.setDescription("High CGPA bar role.");
            highCgpaJob.setCycleName("2026–27");
            jobRepository.save(highCgpaJob);

            JobPosting expiredJob = new JobPosting();
            expiredJob.setId("job-kinetix-expired");
            expiredJob.setInstitutionId(TENANT);
            expiredJob.setCompanyId("comp-kinetix");
            expiredJob.setCompanyName("Kinetix Systems");
            expiredJob.setCompanyCode("KX");
            expiredJob.setTitle("Expired Role");
            expiredJob.setLocation("Bengaluru");
            expiredJob.setMinCgpa(new BigDecimal("6.00"));
            expiredJob.setMaxBacklogs(2);
            expiredJob.setEligibleBranchesJson("[\"All Branches\"]");
            expiredJob.setDeadline(LocalDate.now().minusDays(2));
            expiredJob.setStatus(JobStatus.PUBLISHED);
            expiredJob.setDescription("Past deadline.");
            expiredJob.setCycleName("2026–27");
            jobRepository.save(expiredJob);
        }

        studentToken = login("ananya.nair@college.edu", "Secret@2026");
        officerToken = login("r.mehta@placement.college.edu", "Secret@2026");
        adminToken = login("sysadmin@college.edu", "Secret@2026");
        approvedRecruiterToken = login("talent@kinetixsystems.com", "Secret@2026");
        pendingRecruiterToken = login("hr@heliosrobotics.in", "Secret@2026");
    }

    @Test
    void tc01AndTc15AuthRbacCrossTenantAndDeactivationRevocation() throws Exception {
        // TC-01: Student accesses student profile, blocked from admin/officer endpoints
        mockMvc.perform(get("/api/v1/students/me")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.student.rollNo", is("1RV23CS042")));

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code", is("FORBIDDEN")));

        // Cross-tenant header mismatch blocked
        mockMvc.perform(get("/api/v1/students/me")
                        .header("Authorization", "Bearer " + studentToken)
                        .header("X-Tenant-ID", "t-999"))
                .andExpect(status().isForbidden());

        // TC-15: Missing token returns 401
        mockMvc.perform(get("/api/v1/students/me"))
                .andExpect(status().isUnauthorized());

        // Reauth succeeds
        mockMvc.perform(post("/api/v1/auth/reauth")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"Secret@2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

        // Create and deactivate a user -> immediately revokes tokens & blocks login with generic 401
        String createBody = """
                {
                  "name": "Temp Student",
                  "email": "temp.student@college.edu",
                  "password": "Password@123",
                  "role": "student",
                  "rollNo": "1RV23CS999"
                }
                """;
        MvcResult createRes = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andReturn();
        String tempUserId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asText();
        String tempToken = login("temp.student@college.edu", "Password@123");

        mockMvc.perform(patch("/api/v1/users/" + tempUserId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active", is(false)));

        // Existing token rejected immediately
        mockMvc.perform(get("/api/v1/students/me")
                        .header("Authorization", "Bearer " + tempToken))
                .andExpect(status().isUnauthorized());

        // Subsequent sign-in denied with generic 401
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"temp.student@college.edu\",\"password\":\"Password@123\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tc02DuplicateStudentRollNumberRejected() throws Exception {
        String duplicateRoll = """
                {
                  "name": "Clone Student",
                  "email": "clone.student@college.edu",
                  "password": "Password@123",
                  "role": "student",
                  "rollNo": "1RV23CS042"
                }
                """;
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateRoll))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("CONFLICT")));
    }

    @Test
    void tc03AndTc04ResumeUploadValidationAndAcademicLock() throws Exception {
        byte[] validPdf = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile pdfFile = new MockMultipartFile(
                "file", "Ananya_Resume.pdf", "application/pdf", validPdf
        );

        mockMvc.perform(multipart("/api/v1/students/me/resume")
                        .file(pdfFile)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fileName", is("Ananya_Resume.pdf")));

        // Student can download own resume
        mockMvc.perform(get("/api/v1/students/stu-ananya/resume")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        // TC-04: Non-PDF rejected
        MockMultipartFile exeFile = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "MZ_BAD".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/v1/students/me/resume")
                        .file(exeFile)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code", is("UNSUPPORTED_MEDIA_TYPE")));

        // Verified academic fields locked for student
        mockMvc.perform(put("/api/v1/students/me")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cgpa\":9.99}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void tc05AndTc06CompanyApprovalGateForJobPublishing() throws Exception {
        String jobPayload = """
                {
                  "companyId": "comp-helios",
                  "title": "Robotics Intern",
                  "location": "Bengaluru",
                  "packageLpa": 10.0,
                  "minCgpa": 7.5,
                  "maxBacklogs": 0,
                  "eligibleBranches": ["CSE"],
                  "deadline": "%s",
                  "description": "Robotics firmware internship."
                }
                """.formatted(LocalDate.now().plusDays(15));

        // TC-05: Pending company recruiter blocked from publishing
        mockMvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + pendingRecruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobPayload))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code", is("COMPANY_NOT_APPROVED")));

        // TC-06: Admin approves company, then recruiter can publish
        mockMvc.perform(patch("/api/v1/companies/comp-helios/approval")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approvalStatus\":\"Approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.approvalStatus", is("Approved")));

        mockMvc.perform(post("/api/v1/jobs")
                        .header("Authorization", "Bearer " + pendingRecruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status", is("Published")));
    }

    @Test
    void tc07ToTc14ApplicationsStageProgressionIsolationReportsAndEmptyCycle() throws Exception {
        // TC-07: Ineligible job blocked with unmet criterion
        mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":\"job-kinetix-arch\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code", is("ELIGIBILITY_FAILED")))
                .andExpect(jsonPath("$.message", containsString("9.50 CGPA")));

        // Expired job blocked
        mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":\"job-kinetix-expired\"}"))
                .andExpect(status().isUnprocessableContent());

        // TC-08: Eligible application created
        MvcResult appRes = mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":\"job-kinetix-swe\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.stage", is("Applied")))
                .andReturn();
        String appId = objectMapper.readTree(appRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // TC-09: Duplicate application prevented
        mockMvc.perform(post("/api/v1/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":\"job-kinetix-swe\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code", is("CONFLICT")));

        // TC-10: Pending/other recruiter cannot view Kinetix's applicants or update them
        mockMvc.perform(get("/api/v1/applications")
                        .header("Authorization", "Bearer " + pendingRecruiterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", is(0)));

        mockMvc.perform(patch("/api/v1/applications/" + appId + "/stage")
                        .header("Authorization", "Bearer " + pendingRecruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stage\":\"Shortlisted\"}"))
                .andExpect(status().isForbidden());

        // TC-12: Student cannot alter selection status
        mockMvc.perform(patch("/api/v1/applications/" + appId + "/stage")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stage\":\"Selected\"}"))
                .andExpect(status().isForbidden());

        // Recruiter can shortlist, but cannot set final Selected
        mockMvc.perform(patch("/api/v1/applications/" + appId + "/stage")
                        .header("Authorization", "Bearer " + approvedRecruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stage\":\"Shortlisted\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stage", is("Shortlisted")));

        mockMvc.perform(patch("/api/v1/applications/" + appId + "/stage")
                        .header("Authorization", "Bearer " + approvedRecruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stage\":\"Selected\"}"))
                .andExpect(status().isForbidden());

        // Student cannot withdraw once Shortlisted
        mockMvc.perform(delete("/api/v1/applications/" + appId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isUnprocessableContent());

        // TC-11: Officer marks Selected -> records PlacementRecord + AuditEvent
        mockMvc.perform(patch("/api/v1/applications/" + appId + "/stage")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stage\":\"Selected\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stage", is("Selected")));

        mockMvc.perform(get("/api/v1/placements/dashboard?cycle=2026–27")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.placedStudents", is(1)))
                .andExpect(jsonPath("$.data.avgPackageLpa", is(12.5)));

        // TC-13: Officer exports CSV report
        mockMvc.perform(get("/api/v1/placements/reports/summary.csv?cycle=2026–27")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ananya Nair")));

        // TC-14: Empty cycle shows empty=true and null averages
        mockMvc.perform(get("/api/v1/placements/dashboard?cycle=2027–28")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.empty", is(true)))
                .andExpect(jsonPath("$.data.avgPackageLpa", nullValue()))
                .andExpect(jsonPath("$.data.highestPackageLpa", nullValue()));

        // Audit log contains EXPORT_REPORT & UPDATE_STATUS
        mockMvc.perform(get("/api/v1/audit-events?action=EXPORT_REPORT")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].action", is("EXPORT_REPORT")));
    }

    @Test
    void healthValidationRefreshReuseCompanyRegistrationNotificationsAndOutboxWork() throws Exception {
        // Health endpoint verifies DB
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("UP")))
                .andExpect(jsonPath("$.data.database", is("UP")));

        // Validation error returns standard ApiErrorResponse
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.code", is("VALIDATION_ERROR")))
                .andExpect(jsonPath("$.errors").isArray());

        // Refresh rotation + reuse detection
        String loginBody = objectMapper.writeValueAsString(
                java.util.Map.of("email", "ananya.nair@college.edu", "password", "Secret@2026")
        );
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn();
        String refresh1 = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .path("data").path("refreshToken").asText();

        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("refreshToken", refresh1))))
                .andExpect(status().isOk())
                .andReturn();
        String refresh2 = objectMapper.readTree(refreshRes.getResponse().getContentAsString())
                .path("data").path("refreshToken").asText();

        // Reusing refresh1 revokes family -> refresh2 also fails
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("refreshToken", refresh1))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("refreshToken", refresh2))))
                .andExpect(status().isUnauthorized());

        // Public company registration enters Pending state
        String regCompanyBody = """
                {
                  "name": "Nova Systems",
                  "industry": "FinTech",
                  "headquarters": "Pune",
                  "primaryRecruiter": "Asha Rao",
                  "recruiterEmail": "asha@novasystems.in"
                }
                """;
        mockMvc.perform(post("/api/v1/companies/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regCompanyBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.approvalStatus", is("Pending")));

        // Officer publishes announcement & student marks notifications read
        mockMvc.perform(post("/api/v1/announcements")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Placement Briefing\",\"body\":\"Report at 10 AM.\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/announcements")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title", is("Placement Briefing")));

        mockMvc.perform(patch("/api/v1/notifications/read-all")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());

        // Outbox relay processes pending events cleanly
        outboxRelayJob.processPendingEvents();
    }

    private void ensureUser(
            String id,
            String name,
            String email,
            String passwordHash,
            UserRole role,
            String companyId,
            String rollNo
    ) {
        if (userRepository.findByInstitutionIdAndEmailIgnoreCase(TENANT, email).isEmpty()) {
            AppUser u = new AppUser();
            u.setId(id);
            u.setInstitutionId(TENANT);
            u.setName(name);
            u.setEmail(email);
            u.setPasswordHash(passwordHash);
            u.setRole(role);
            u.setActive(true);
            u.setCompanyId(companyId);
            u.setRollNo(rollNo);
            userRepository.save(u);
        }
    }

    private String login(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(java.util.Map.of("email", email, "password", password));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("accessToken").asText();
    }
}
