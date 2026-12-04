package com.studenthelp.backend.config;

import com.studenthelp.backend.company.Company;
import com.studenthelp.backend.company.CompanyApprovalStatus;
import com.studenthelp.backend.company.CompanyRepository;
import com.studenthelp.backend.iam.AppUser;
import com.studenthelp.backend.iam.AppUserRepository;
import com.studenthelp.backend.iam.UserRole;
import com.studenthelp.backend.job.JobPosting;
import com.studenthelp.backend.job.JobPostingRepository;
import com.studenthelp.backend.job.JobStatus;
import com.studenthelp.backend.notification.Announcement;
import com.studenthelp.backend.notification.AnnouncementRepository;
import com.studenthelp.backend.notification.PlacementNotification;
import com.studenthelp.backend.notification.NotificationRepository;
import com.studenthelp.backend.placement.PlacementRecord;
import com.studenthelp.backend.placement.PlacementRecordRepository;
import com.studenthelp.backend.student.StudentProfile;
import com.studenthelp.backend.student.StudentProfileRepository;
import com.studenthelp.backend.tenant.PlacementCycle;
import com.studenthelp.backend.tenant.PlacementCycleRepository;
import com.studenthelp.backend.tenant.TenantContext;
import com.studenthelp.backend.tenant.TenantService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Component
@ConditionalOnProperty(name = "app.seed.demo-data", havingValue = "true")
public class DemoSeedRunner implements CommandLineRunner {

    private final TenantService tenantService;
    private final AppUserRepository userRepository;
    private final StudentProfileRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final JobPostingRepository jobRepository;
    private final PlacementCycleRepository cycleRepository;
    private final PlacementRecordRepository recordRepository;
    private final AnnouncementRepository announcementRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoSeedRunner(
            TenantService tenantService,
            AppUserRepository userRepository,
            StudentProfileRepository studentRepository,
            CompanyRepository companyRepository,
            JobPostingRepository jobRepository,
            PlacementCycleRepository cycleRepository,
            PlacementRecordRepository recordRepository,
            AnnouncementRepository announcementRepository,
            NotificationRepository notificationRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.tenantService = tenantService;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.cycleRepository = cycleRepository;
        this.recordRepository = recordRepository;
        this.announcementRepository = announcementRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        String tenantId = TenantContext.DEFAULT_TENANT_ID;
        tenantService.ensureDefaultTenant(tenantId, "R.V. Institute of Technology", "rvit");

        if (userRepository.findByInstitutionIdOrderByCreatedAtDesc(tenantId).isEmpty()) {
            String demoHash = passwordEncoder.encode("DemoPass@2026");

            saveUser("usr-student-1", tenantId, "Ananya Nair", "ananya.nair@college.edu", demoHash, UserRole.STUDENT, null, "1RV23CS042");
            saveUser("usr-officer-1", tenantId, "Dr. Rajesh Mehta", "r.mehta@placement.college.edu", demoHash, UserRole.OFFICER, null, null);
            saveUser("usr-recruiter-1", tenantId, "Meera Krishnan", "talent@kinetixsystems.com", demoHash, UserRole.RECRUITER, "comp-kinetix", null);
            saveUser("usr-recruiter-2", tenantId, "Vikram Rao", "hr@heliosrobotics.in", demoHash, UserRole.RECRUITER, "comp-helios", null);
            saveUser("usr-admin-1", tenantId, "System Admin", "sysadmin@college.edu", demoHash, UserRole.ADMIN, null, null);

            StudentProfile stu = new StudentProfile();
            stu.setId("stu-ananya");
            stu.setInstitutionId(tenantId);
            stu.setUserId("usr-student-1");
            stu.setRollNo("1RV23CS042");
            stu.setFullName("Ananya Nair");
            stu.setEmail("ananya.nair@college.edu");
            stu.setPhone("+91 98450 21904");
            stu.setBranch("CSE");
            stu.setBranchFull("B.Tech Computer Science");
            stu.setCgpa(new BigDecimal("8.42"));
            stu.setActiveBacklogs(0);
            stu.setGraduationYear("2027");
            stu.setVerified(true);
            stu.setVerifiedBy("Dr. Rajesh Mehta");
            stu.setSkillsJson("[\"Java & Spring Boot\",\"React.js\",\"SQL / MySQL\",\"AWS Cloud Practitioner\"]");
            studentRepository.save(stu);
        }

        if (companyRepository.findByInstitutionIdOrderBySubmittedAtDesc(tenantId).isEmpty()) {
            saveCompany("comp-kinetix", tenantId, "Kinetix Systems Pvt. Ltd.", "KX", "Enterprise Cloud & Distributed Systems", "Bengaluru, Karnataka", "Meera Krishnan", "talent@kinetixsystems.com", CompanyApprovalStatus.APPROVED, "Approved on 14 Oct 2026");
            saveCompany("comp-finbridge", tenantId, "FinBridge Analytics", "FB", "Financial Data & Risk Intelligence", "Mumbai, Maharashtra", "Siddharth Kulkarni", "campus@finbridge.in", CompanyApprovalStatus.APPROVED, "Approved on 22 Oct 2026");
            saveCompany("comp-voltedge", tenantId, "VoltEdge Mobility", "VE", "EV Powertrain & Embedded Firmware", "Pune, Maharashtra", "Neha Deshpande", "hiring@voltedge.io", CompanyApprovalStatus.APPROVED, "Approved on 02 Nov 2026");
            saveCompany("comp-veridian", tenantId, "Veridian Cloud", "VC", "Cloud Infrastructure & SRE", "Hyderabad, Telangana", "Karthik Iyer", "careers@veridiancloud.com", CompanyApprovalStatus.APPROVED, "Approved on 05 Nov 2026");
            saveCompany("comp-helios", tenantId, "Helios Robotics India", "HR", "Autonomous Warehouse Robotics", "Bengaluru, Karnataka", "Vikram Rao", "hr@heliosrobotics.in", CompanyApprovalStatus.PENDING, "Awaiting administrator verification");
        }

        if (cycleRepository.findByInstitutionIdOrderByCycleNameDesc(tenantId).isEmpty()) {
            saveCycle("cyc-2026-27", tenantId, "2026–27", 642, "ACTIVE");
            saveCycle("cyc-2025-26", tenantId, "2025–26", 598, "CLOSED");
            saveCycle("cyc-2027-28", tenantId, "2027–28", 0, "CONFIGURED");
        }

        if (jobRepository.findByInstitutionIdOrderByCreatedAtDesc(tenantId).isEmpty()) {
            saveJob("job-kinetix-swe", tenantId, "comp-kinetix", "Kinetix Systems", "KX", "Software Engineer", "Bengaluru", new BigDecimal("12.50"), new BigDecimal("7.50"), 0, "[\"CSE\",\"ISE\"]", LocalDate.of(2026, 12, 14), "Build distributed backend services in Java and Spring Boot.");
            saveJob("job-finbridge-da", tenantId, "comp-finbridge", "FinBridge Analytics", "FB", "Data Analyst", "Mumbai", new BigDecimal("9.80"), new BigDecimal("7.00"), 0, "[\"All Branches\"]", LocalDate.of(2026, 12, 6), "Analyze institutional transaction datasets using SQL and Python.");
            saveJob("job-voltedge-emb", tenantId, "comp-voltedge", "VoltEdge Mobility", "VE", "Embedded Engineer", "Pune", new BigDecimal("11.00"), new BigDecimal("7.50"), 0, "[\"ECE\",\"EEE\"]", LocalDate.of(2026, 12, 18), "Design firmware for battery management controllers.");
            saveJob("job-veridian-ca", tenantId, "comp-veridian", "Veridian Cloud", "VC", "Cloud Analyst", "Hyderabad", new BigDecimal("8.40"), new BigDecimal("8.00"), 0, "[\"CSE\"]", LocalDate.of(2026, 12, 10), "Monitor cloud infrastructure telemetry and Terraform pipelines.");
        }

        if (recordRepository.findByInstitutionIdOrderByVerifiedAtDesc(tenantId).isEmpty()) {
            PlacementRecord rec = new PlacementRecord();
            rec.setId("plc-seed-1");
            rec.setInstitutionId(tenantId);
            rec.setCycleName("2026–27");
            rec.setStudentId("stu-kavya");
            rec.setStudentName("Kavya Sharma");
            rec.setBranch("CSE");
            rec.setCompanyId("comp-kinetix");
            rec.setCompanyName("Kinetix Systems");
            rec.setJobId("job-kinetix-swe");
            rec.setJobTitle("Software Engineer");
            rec.setPackageLpa(new BigDecimal("12.50"));
            rec.setOutcome("Placed (Verified)");
            rec.setVerifiedBy("Dr. Rajesh Mehta (Officer)");
            recordRepository.save(rec);
        }

        if (announcementRepository.findByInstitutionIdAndActiveTrueOrderByPostedAtDesc(tenantId).isEmpty()) {
            Announcement ann = new Announcement();
            ann.setId("ann-1");
            ann.setInstitutionId(tenantId);
            ann.setTitle("Kinetix Pre-Placement Talk");
            ann.setBody("Mandatory briefing for eligible CSE and ISE candidates on 5 Dec 2026 at 10:30 AM in Auditorium B.");
            ann.setPostedBy("Placement Cell");
            announcementRepository.save(ann);
        }

        if (notificationRepository.findByInstitutionIdAndUserIdOrderByCreatedAtDesc(tenantId, "usr-student-1").isEmpty()) {
            PlacementNotification n = new PlacementNotification();
            n.setId("not-seed-1");
            n.setInstitutionId(tenantId);
            n.setUserId("usr-student-1");
            n.setTitle("Academic Record Verified");
            n.setMessage("Placement Office verified your 8.42 CGPA and 0 active backlogs.");
            n.setTargetScreen("student-profile");
            n.setUnread(true);
            notificationRepository.save(n);
        }
    }

    private void saveUser(
            String id,
            String tenantId,
            String name,
            String email,
            String passwordHash,
            UserRole role,
            String companyId,
            String rollNo
    ) {
        AppUser u = new AppUser();
        u.setId(id);
        u.setInstitutionId(tenantId);
        u.setName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordHash);
        u.setRole(role);
        u.setActive(true);
        u.setCompanyId(companyId);
        u.setRollNo(rollNo);
        userRepository.save(u);
    }

    private void saveCompany(
            String id,
            String tenantId,
            String name,
            String code,
            String industry,
            String hq,
            String recruiter,
            String email,
            CompanyApprovalStatus status,
            String note
    ) {
        Company c = new Company();
        c.setId(id);
        c.setInstitutionId(tenantId);
        c.setName(name);
        c.setShortCode(code);
        c.setIndustry(industry);
        c.setHeadquarters(hq);
        c.setPrimaryRecruiter(recruiter);
        c.setRecruiterEmail(email);
        c.setApprovalStatus(status);
        c.setApprovalNote(note);
        companyRepository.save(c);
    }

    private void saveCycle(String id, String tenantId, String name, int eligibleStudents, String status) {
        PlacementCycle cycle = new PlacementCycle();
        cycle.setId(id);
        cycle.setInstitutionId(tenantId);
        cycle.setCycleName(name);
        cycle.setEligibleStudents(eligibleStudents);
        cycle.setStatus(status);
        cycleRepository.save(cycle);
    }

    private void saveJob(
            String id,
            String tenantId,
            String companyId,
            String companyName,
            String code,
            String title,
            String location,
            BigDecimal packageLpa,
            BigDecimal minCgpa,
            int maxBacklogs,
            String branchesJson,
            LocalDate deadline,
            String description
    ) {
        JobPosting j = new JobPosting();
        j.setId(id);
        j.setInstitutionId(tenantId);
        j.setCompanyId(companyId);
        j.setCompanyName(companyName);
        j.setCompanyCode(code);
        j.setTitle(title);
        j.setLocation(location);
        j.setPackageLpa(packageLpa);
        j.setMinCgpa(minCgpa);
        j.setMaxBacklogs(maxBacklogs);
        j.setEligibleBranchesJson(branchesJson);
        j.setDeadline(deadline);
        j.setStatus(JobStatus.PUBLISHED);
        j.setDescription(description);
        j.setCycleName("2026–27");
        j.setCreatedAt(Instant.now());
        jobRepository.save(j);
    }
}
