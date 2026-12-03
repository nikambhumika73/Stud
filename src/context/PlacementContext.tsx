import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import {
  INITIAL_ANNOUNCEMENTS,
  INITIAL_APPLICATIONS,
  INITIAL_AUDIT_EVENTS,
  INITIAL_COMPANIES,
  INITIAL_CYCLES,
  INITIAL_INSTITUTION_SETTINGS,
  INITIAL_JOBS,
  INITIAL_NOTIFICATIONS,
  INITIAL_RESUME,
  INITIAL_STUDENT_PROFILE,
  INITIAL_USERS,
} from '../data/initialData';
import {
  Announcement,
  Application,
  ApplicationStage,
  AuditEvent,
  Company,
  CompanyApprovalStatus,
  CycleMetrics,
  InstitutionSettings,
  JobPosting,
  ManagedUser,
  PlacementNotification,
  ResumeRecord,
  ScreenId,
  StudentProfile,
  UserRole,
} from '../types/placement';

const STORAGE_KEY = 'studenthelp_portal_state_v1';

export interface EligibilityResult {
  eligible: boolean;
  badgeLabel: string;
  reason: string;
  tone: 'success' | 'warning' | 'error';
}

interface PersistedState {
  student: StudentProfile;
  resume: ResumeRecord;
  companies: Company[];
  jobs: JobPosting[];
  applications: Application[];
  users: ManagedUser[];
  auditEvents: AuditEvent[];
  notifications: PlacementNotification[];
  announcements: Announcement[];
  cycles: Record<string, CycleMetrics>;
  selectedCycle: string;
  institutionSettings: InstitutionSettings;
}

interface PlacementContextValue extends PersistedState {
  isAuthenticated: boolean;
  sessionExpired: boolean;
  currentRole: UserRole;
  currentUserEmail: string;
  currentActorName: string;
  currentRecruiterCompanyId: string;
  activeScreen: ScreenId;
  toastMessage: string | null;
  showToast: (msg: string) => void;
  signIn: (role: UserRole, email: string) => { ok: boolean; error?: string };
  signOut: () => void;
  triggerSessionExpiry: () => void;
  reauthenticate: (password: string) => { ok: boolean; error?: string };
  navigateTo: (screen: ScreenId) => void;
  setSelectedCycle: (cycle: string) => void;
  evaluateEligibility: (job: JobPosting, student?: StudentProfile) => EligibilityResult;
  isJobDeadlinePassed: (deadline: string) => boolean;
  getStudentApplicationForJob: (jobId: string) => Application | undefined;
  updateStudentProfile: (updates: Partial<StudentProfile>) => void;
  verifyStudentAcademic: (cgpa: number, activeBacklogs: number, branch: string, verified: boolean) => void;
  replaceResume: (file: File) => { ok: boolean; message: string };
  submitApplication: (jobId: string) => { ok: boolean; message: string };
  withdrawApplication: (applicationId: string) => { ok: boolean; message: string };
  updateApplicationStage: (applicationId: string, stage: ApplicationStage) => void;
  updateCompanyProfile: (companyId: string, updates: Partial<Company>) => void;
  decideCompanyApproval: (companyId: string, status: CompanyApprovalStatus) => void;
  publishJob: (input: {
    id?: string;
    companyId: string;
    title: string;
    location: string;
    packageLpa: number | null;
    minCgpa: number;
    maxBacklogs: number;
    eligibleBranches: string[];
    deadline: string;
    description: string;
  }) => { ok: boolean; message: string };
  toggleJobStatus: (jobId: string) => void;
  exportPlacementCsv: (cycleFilter: string, branchFilter: string) => void;
  exportShortlistCsv: (jobIdFilter: string) => void;
  createUser: (user: { name: string; email: string; role: UserRole; rollNo?: string; companyId?: string }) => {
    ok: boolean;
    message: string;
  };
  toggleUserActive: (userId: string) => void;
  updateUserRole: (userId: string, role: UserRole) => void;
  updateInstitutionSettings: (updates: Partial<InstitutionSettings>) => void;
  markNotificationRead: (id: string) => void;
  markAllNotificationsRead: () => void;
  publishAnnouncement: (title: string, body: string) => void;
  resetDemoData: () => void;
}

const DEFAULT_PERSISTED: PersistedState = {
  student: INITIAL_STUDENT_PROFILE,
  resume: INITIAL_RESUME,
  companies: INITIAL_COMPANIES,
  jobs: INITIAL_JOBS,
  applications: INITIAL_APPLICATIONS,
  users: INITIAL_USERS,
  auditEvents: INITIAL_AUDIT_EVENTS,
  notifications: INITIAL_NOTIFICATIONS,
  announcements: INITIAL_ANNOUNCEMENTS,
  cycles: INITIAL_CYCLES,
  selectedCycle: '2026–27',
  institutionSettings: INITIAL_INSTITUTION_SETTINGS,
};

function formatNowIst(): string {
  const d = new Date();
  const yyyy = d.getFullYear();
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const dd = String(d.getDate()).padStart(2, '0');
  const hh = String(d.getHours()).padStart(2, '0');
  const min = String(d.getMinutes()).padStart(2, '0');
  return `${yyyy}-${mm}-${dd} ${hh}:${min} IST`;
}

function formatDateShort(): string {
  const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  const d = new Date();
  return `${d.getDate()} ${months[d.getMonth()]} ${d.getFullYear()}`;
}

function parseDeadlineEndOfDay(deadline: string): number | null {
  const trimmed = deadline.trim();
  if (!trimmed) return null;

  // ISO format YYYY-MM-DD
  const isoMatch = /^(\d{4})-(\d{2})-(\d{2})$/.exec(trimmed);
  if (isoMatch) {
    const dt = new Date(Number(isoMatch[1]), Number(isoMatch[2]) - 1, Number(isoMatch[3]), 23, 59, 59, 999);
    return Number.isNaN(dt.getTime()) ? null : dt.getTime();
  }

  // DD MMM YYYY format (e.g. "14 Dec 2026")
  const months: Record<string, number> = {
    jan: 0,
    feb: 1,
    mar: 2,
    apr: 3,
    may: 4,
    jun: 5,
    jul: 6,
    aug: 7,
    sep: 8,
    oct: 9,
    nov: 10,
    dec: 11,
  };
  const dmyMatch = /^(\d{1,2})\s+([A-Za-z]{3,})\s+(\d{4})$/.exec(trimmed);
  if (dmyMatch) {
    const monthIndex = months[dmyMatch[2].slice(0, 3).toLowerCase()];
    if (monthIndex !== undefined) {
      const dt = new Date(Number(dmyMatch[3]), monthIndex, Number(dmyMatch[1]), 23, 59, 59, 999);
      return Number.isNaN(dt.getTime()) ? null : dt.getTime();
    }
  }

  const fallback = Date.parse(trimmed);
  return Number.isNaN(fallback) ? null : fallback;
}

function downloadCsv(filename: string, headers: string[], rows: string[][]): void {
  const escape = (val: string) => `"${String(val).replace(/"/g, '""')}"`;
  const csvContent = [headers.map(escape).join(','), ...rows.map((r) => r.map(escape).join(','))].join('\n');
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.setAttribute('download', filename);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}

const ROLE_DEFAULT_SCREEN: Record<UserRole, ScreenId> = {
  student: 'student-dashboard',
  officer: 'placement-dashboard',
  recruiter: 'company-workspace',
  admin: 'user-administration',
};

const ROLE_ACTOR_LABEL: Record<UserRole, string> = {
  student: 'Ananya Nair (Student)',
  officer: 'Dr. Rajesh Mehta (Officer)',
  recruiter: 'Meera Krishnan (Recruiter)',
  admin: 'System Admin',
};

const ROLE_TITLE_LABEL: Record<UserRole, string> = {
  student: 'Student',
  officer: 'Officer',
  recruiter: 'Recruiter',
  admin: 'Admin',
};

const PlacementContext = createContext<PlacementContextValue | null>(null);

export const PlacementProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [state, setState] = useState<PersistedState>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw) as Partial<PersistedState>;
        return {
          ...DEFAULT_PERSISTED,
          ...parsed,
          institutionSettings: {
            ...DEFAULT_PERSISTED.institutionSettings,
            ...(parsed.institutionSettings || {}),
          },
        };
      }
    } catch {
      // Ignore corrupted localStorage
    }
    return DEFAULT_PERSISTED;
  });

  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [sessionExpired, setSessionExpired] = useState(false);
  const [currentRole, setCurrentRole] = useState<UserRole>('student');
  const [currentUserEmail, setCurrentUserEmail] = useState<string>('ananya.nair@college.edu');
  const [currentActorName, setCurrentActorName] = useState<string>(ROLE_ACTOR_LABEL.student);
  const [currentRecruiterCompanyId, setCurrentRecruiterCompanyId] = useState<string>('comp-kinetix');
  const [activeScreen, setActiveScreen] = useState<ScreenId>('sign-in');
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const lastActivityRef = useRef<number>(Date.now());

  useEffect(() => {
    try {
      const serializable: PersistedState = {
        ...state,
        resume: {
          ...state.resume,
          previewUrl: undefined,
        },
      };
      localStorage.setItem(STORAGE_KEY, JSON.stringify(serializable));
    } catch {
      // Ignore storage quota issues
    }
  }, [state]);

  // Configurable idle session expiration (FR-AUTH-05, TC-15)
  useEffect(() => {
    if (!isAuthenticated || sessionExpired) return;
    const timeoutMs = Math.max(1, state.institutionSettings.sessionTimeoutMinutes) * 60_000;

    const markActive = () => {
      lastActivityRef.current = Date.now();
    };

    window.addEventListener('pointerdown', markActive);
    window.addEventListener('keydown', markActive);

    const timer = window.setInterval(() => {
      if (Date.now() - lastActivityRef.current >= timeoutMs) {
        setSessionExpired(true);
      }
    }, 15_000);

    return () => {
      window.removeEventListener('pointerdown', markActive);
      window.removeEventListener('keydown', markActive);
      window.clearInterval(timer);
    };
  }, [isAuthenticated, sessionExpired, state.institutionSettings.sessionTimeoutMinutes]);

  const showToast = useCallback((msg: string) => {
    setToastMessage(msg);
    window.setTimeout(() => {
      setToastMessage((prev) => (prev === msg ? null : prev));
    }, 3400);
  }, []);

  const appendAudit = (
    prev: PersistedState,
    action: AuditEvent['action'],
    targetRecord: string,
    details: string,
    actorOverride?: string,
  ): AuditEvent[] => {
    const newEvent: AuditEvent = {
      id: `aud-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      timestamp: formatNowIst(),
      actor: actorOverride || currentActorName,
      action,
      targetRecord,
      details,
    };
    return [newEvent, ...prev.auditEvents];
  };

  const requireActiveSession = (): boolean => {
    if (!isAuthenticated || sessionExpired) {
      showToast('Session expired — please re-authenticate before continuing.');
      return false;
    }
    lastActivityRef.current = Date.now();
    return true;
  };

  const signIn = (role: UserRole, email: string): { ok: boolean; error?: string } => {
    const normalizedEmail = email.trim().toLowerCase();
    const matchedUser = state.users.find((u) => u.email.toLowerCase() === normalizedEmail);
    if (matchedUser && !matchedUser.active) {
      return {
        ok: false,
        error: 'Unable to sign in. Please verify your institutional credentials or contact an administrator.',
      };
    }

    const matchedCompany = state.companies.find(
      (c) => c.id === matchedUser?.companyId || c.recruiterEmail.toLowerCase() === normalizedEmail,
    );

    const resolvedActor = matchedUser
      ? `${matchedUser.name}${matchedUser.role === 'admin' ? '' : ` (${ROLE_TITLE_LABEL[role]})`}`
      : matchedCompany && role === 'recruiter'
        ? `${matchedCompany.primaryRecruiter} (Recruiter)`
        : ROLE_ACTOR_LABEL[role];

    setCurrentRole(role);
    setCurrentUserEmail(email.trim());
    setCurrentActorName(resolvedActor);
    if (role === 'recruiter') {
      setCurrentRecruiterCompanyId(matchedCompany?.id || 'comp-kinetix');
    } else {
      setCurrentRecruiterCompanyId('comp-kinetix');
    }
    lastActivityRef.current = Date.now();
    setSessionExpired(false);
    setIsAuthenticated(true);
    setActiveScreen(ROLE_DEFAULT_SCREEN[role]);
    return { ok: true };
  };

  const signOut = () => {
    setIsAuthenticated(false);
    setSessionExpired(false);
    setActiveScreen('sign-in');
  };

  const triggerSessionExpiry = () => {
    if (!isAuthenticated) return;
    setSessionExpired(true);
    showToast('Session expired. Authentication required before performing protected actions.');
  };

  const reauthenticate = (password: string): { ok: boolean; error?: string } => {
    if (!password.trim()) {
      return { ok: false, error: 'Please enter your password to unlock your session.' };
    }
    lastActivityRef.current = Date.now();
    setSessionExpired(false);
    showToast('Session re-authenticated');
    return { ok: true };
  };

  const navigateTo = (screen: ScreenId) => {
    if (screen === 'sign-in') {
      signOut();
      return;
    }
    if (sessionExpired) {
      showToast('Session expired — please re-authenticate before switching modules.');
      return;
    }
    // Enforce student isolation (TC-01): students cannot open staff/admin screens
    const staffScreens: ScreenId[] = [
      'placement-dashboard',
      'company-workspace',
      'job-editor',
      'applicant-management',
      'placement-reports',
      'user-administration',
      'audit-log',
    ];
    if (currentRole === 'student' && staffScreens.includes(screen)) {
      showToast('Access restricted: Student accounts cannot access staff portals.');
      return;
    }
    lastActivityRef.current = Date.now();
    setIsAuthenticated(true);
    setActiveScreen(screen);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const setSelectedCycle = (cycle: string) => {
    setState((prev) => ({ ...prev, selectedCycle: cycle }));
  };

  const isJobDeadlinePassed = (deadline: string): boolean => {
    const endMs = parseDeadlineEndOfDay(deadline);
    if (endMs === null) return false;
    return Date.now() > endMs;
  };

  const getStudentApplicationForJob = (jobId: string): Application | undefined => {
    return state.applications.find(
      (app) => app.jobId === jobId && app.studentId === state.student.id,
    );
  };

  const evaluateEligibility = (job: JobPosting, studentProfile?: StudentProfile): EligibilityResult => {
    const stu = studentProfile || state.student;

    if (job.status === 'Closed' || isJobDeadlinePassed(job.deadline)) {
      return {
        eligible: false,
        badgeLabel: isJobDeadlinePassed(job.deadline) && job.status !== 'Closed' ? 'Expired' : 'Closed',
        reason: isJobDeadlinePassed(job.deadline)
          ? `Deadline (${job.deadline}) has passed — opportunity is closed`
          : 'Opportunity is closed to new applications',
        tone: 'error',
      };
    }

    if (!stu.verified) {
      return {
        eligible: false,
        badgeLabel: 'Unverified',
        reason: 'Academic record awaiting Placement Office verification',
        tone: 'warning',
      };
    }

    const branchAllowed =
      job.eligibleBranches.some((b) => b.toLowerCase() === 'all branches') ||
      job.eligibleBranches.some((b) => b.toLowerCase() === stu.branch.toLowerCase());

    if (!branchAllowed) {
      return {
        eligible: false,
        badgeLabel: 'Branch Unmet',
        reason: `Requires ${job.eligibleBranches.join(' or ')} branch`,
        tone: 'error',
      };
    }

    if (stu.cgpa < job.minCgpa) {
      return {
        eligible: false,
        badgeLabel: 'CGPA Unmet',
        reason: `Requires minimum ${job.minCgpa.toFixed(2)} CGPA (yours: ${stu.cgpa.toFixed(2)})`,
        tone: 'error',
      };
    }

    if (stu.activeBacklogs > job.maxBacklogs) {
      return {
        eligible: false,
        badgeLabel: 'Backlog Unmet',
        reason: `Allows max ${job.maxBacklogs} active backlogs`,
        tone: 'error',
      };
    }

    if (job.closingSoon) {
      return {
        eligible: true,
        badgeLabel: 'Closing Soon',
        reason: `Eligible • Deadline ${job.deadline}`,
        tone: 'warning',
      };
    }

    return {
      eligible: true,
      badgeLabel: 'Eligible',
      reason: 'Meets all configured criteria',
      tone: 'success',
    };
  };

  const updateStudentProfile = (updates: Partial<StudentProfile>) => {
    if (!requireActiveSession()) return;
    const allowAcademicEdits =
      !state.institutionSettings.lockVerifiedAcademics && !state.student.verified;

    setState((prev) => ({
      ...prev,
      student: {
        ...prev.student,
        fullName: updates.fullName ?? prev.student.fullName,
        email: updates.email ?? prev.student.email,
        phone: updates.phone ?? prev.student.phone,
        skills: updates.skills ?? prev.student.skills,
        ...(allowAcademicEdits
          ? {
              cgpa: updates.cgpa ?? prev.student.cgpa,
              activeBacklogs: updates.activeBacklogs ?? prev.student.activeBacklogs,
              branch: updates.branch ?? prev.student.branch,
            }
          : {}),
      },
    }));
    showToast('Profile details saved');
  };

  const verifyStudentAcademic = (cgpa: number, activeBacklogs: number, branch: string, verified: boolean) => {
    if (!requireActiveSession()) return;
    if (currentRole !== 'officer' && currentRole !== 'admin') {
      showToast('Unauthorized: Only Placement Officers or Administrators can verify academic records.');
      return;
    }
    setState((prev) => {
      const nextStudent: StudentProfile = {
        ...prev.student,
        cgpa,
        activeBacklogs,
        branch,
        verified,
        verifiedBy: currentActorName,
      };
      return {
        ...prev,
        student: nextStudent,
        auditEvents: appendAudit(
          prev,
          'VERIFY_STUDENT',
          `${nextStudent.fullName} (${nextStudent.rollNo})`,
          `CGPA ${cgpa.toFixed(2)}, Backlogs ${activeBacklogs}, Branch ${branch}, Verified=${verified}`,
        ),
      };
    });
    showToast('Student academic record updated and logged');
  };

  const replaceResume = (file: File): { ok: boolean; message: string } => {
    if (!requireActiveSession()) {
      return { ok: false, message: 'Session expired. Please re-authenticate to upload your resume.' };
    }
    const isPdf = file.type === 'application/pdf' || file.name.toLowerCase().endsWith('.pdf');
    if (!isPdf) {
      return { ok: false, message: 'Unsupported file type. Please upload a PDF document.' };
    }
    const maxBytes = 2 * 1024 * 1024;
    if (file.size > maxBytes) {
      return { ok: false, message: 'File exceeds 2 MB limit. Please upload a smaller PDF.' };
    }

    const sizeKb = Math.max(1, Math.round(file.size / 1024));
    const sizeLabel = sizeKb >= 1024 ? `${(sizeKb / 1024).toFixed(2)} MB` : `${sizeKb} KB`;
    const previewUrl = URL.createObjectURL(file);

    setState((prev) => ({
      ...prev,
      resume: {
        fileName: file.name,
        sizeLabel,
        uploadedAt: formatDateShort(),
        previewUrl,
      },
      auditEvents: appendAudit(
        prev,
        'UPLOAD_RESUME',
        `${prev.student.rollNo} — ${file.name}`,
        `Active resume updated (${sizeLabel})`,
        `${prev.student.fullName} (Student)`,
      ),
    }));
    showToast(`Uploaded ${file.name} successfully`);
    return { ok: true, message: `Uploaded ${file.name} successfully.` };
  };

  const submitApplication = (jobId: string): { ok: boolean; message: string } => {
    if (!requireActiveSession()) {
      return { ok: false, message: 'Session expired. Please re-authenticate before applying.' };
    }
    const job = state.jobs.find((j) => j.id === jobId);
    if (!job) {
      return { ok: false, message: 'Opportunity not found.' };
    }
    const existing = getStudentApplicationForJob(jobId);
    if (existing) {
      return { ok: false, message: `Already applied to ${job.title} (${existing.stage}).` };
    }
    const elig = evaluateEligibility(job);
    if (!elig.eligible) {
      return { ok: false, message: `Eligibility check failed: ${elig.reason}` };
    }

    const nowShort = formatDateShort();
    const newApp: Application = {
      id: `app-${Math.floor(4110 + Math.random() * 880)}`,
      jobId: job.id,
      studentId: state.student.id,
      studentName: state.student.fullName,
      studentRollNo: state.student.rollNo,
      studentCgpa: state.student.cgpa,
      studentBranch: state.student.branch,
      resumeFileName: state.resume.fileName,
      companyId: job.companyId,
      companyName: job.companyName,
      jobTitle: job.title,
      location: job.location,
      packageLpa: job.packageLpa,
      appliedDate: nowShort,
      stage: 'Applied',
      statusNote: `Submitted ${nowShort} • Under recruiter review`,
      cycle: job.cycle,
      history: [
        {
          stage: 'Applied',
          actor: `${state.student.fullName} (Student)`,
          timestamp: formatNowIst(),
        },
      ],
    };

    setState((prev) => ({
      ...prev,
      applications: [newApp, ...prev.applications],
      notifications: [
        {
          id: `not-${Date.now()}`,
          title: `Application submitted: ${job.title}`,
          message: `Your application for ${job.companyName} using ${prev.resume.fileName} is confirmed.`,
          timestamp: nowShort,
          unread: true,
          targetScreen: 'my-applications',
        },
        ...prev.notifications,
      ],
      auditEvents: appendAudit(
        prev,
        'SUBMIT_APPLICATION',
        `${job.companyName} — ${job.title}`,
        `${prev.student.fullName} (${prev.student.rollNo}) applied with ${prev.resume.fileName}`,
        `${prev.student.fullName} (Student)`,
      ),
    }));

    showToast(`Application submitted for ${job.title}`);
    return { ok: true, message: `Application submitted for ${job.title}` };
  };

  const withdrawApplication = (applicationId: string): { ok: boolean; message: string } => {
    if (!requireActiveSession()) {
      return { ok: false, message: 'Session expired. Please re-authenticate.' };
    }
    if (!state.institutionSettings.allowApplicationWithdrawal) {
      showToast('Application withdrawal is disabled by institutional policy.');
      return { ok: false, message: 'Application withdrawal is disabled by institutional policy.' };
    }
    const targetApp = state.applications.find(
      (a) => a.id === applicationId && a.studentId === state.student.id,
    );
    if (!targetApp) {
      return { ok: false, message: 'Application record not found.' };
    }
    if (targetApp.stage !== 'Applied') {
      const msg = `Cannot withdraw after application reaches ${targetApp.stage} stage.`;
      showToast(msg);
      return { ok: false, message: msg };
    }

    setState((prev) => ({
      ...prev,
      applications: prev.applications.filter((a) => a.id !== applicationId),
      auditEvents: appendAudit(
        prev,
        'WITHDRAW_APPLICATION',
        `${targetApp.companyName} — ${targetApp.jobTitle}`,
        `${prev.student.fullName} (${prev.student.rollNo}) withdrew application #${targetApp.id.replace('app-', '')}`,
        `${prev.student.fullName} (Student)`,
      ),
    }));
    showToast(`Withdrew application for ${targetApp.jobTitle}`);
    return { ok: true, message: `Withdrew application for ${targetApp.jobTitle}` };
  };

  const updateApplicationStage = (applicationId: string, stage: ApplicationStage) => {
    if (!requireActiveSession()) return;
    if (currentRole === 'student') {
      showToast('Unauthorized: Students cannot modify selection outcomes.');
      return;
    }

    const targetApp = state.applications.find((a) => a.id === applicationId);
    if (!targetApp) return;

    if (currentRole === 'recruiter') {
      if (targetApp.companyId !== currentRecruiterCompanyId) {
        showToast('Access denied: Recruiters cannot modify applications for another company.');
        return;
      }
      if (targetApp.stage === 'Selected') {
        showToast('Final verified outcome is locked and can only be modified by a Placement Officer.');
        return;
      }
      if (stage === 'Selected') {
        showToast('Policy check: Recruiters can shortlist or reject; Placement Officers verify final Selected outcomes.');
        return;
      }
    }

    const actor = currentActorName;
    setState((prev) => {
      const appInState = prev.applications.find((a) => a.id === applicationId);
      if (!appInState) return prev;

      const noteByStage: Record<ApplicationStage, string> = {
        Applied: `Submitted ${appInState.appliedDate} • Under recruiter review`,
        Shortlisted: `Shortlisted on ${formatDateShort()} by ${actor}`,
        Selected: `Selected! Verified placement outcome recorded on ${formatDateShort()}`,
        Rejected: `Closed on ${formatDateShort()} • Not selected`,
      };

      const updatedApps = prev.applications.map((a) =>
        a.id === applicationId
          ? {
              ...a,
              stage,
              statusNote: noteByStage[stage],
              history: [
                ...a.history,
                {
                  stage,
                  actor,
                  timestamp: formatNowIst(),
                },
              ],
            }
          : a,
      );

      const nextCycles = { ...prev.cycles };
      const cycleData = nextCycles[appInState.cycle];
      if (cycleData && stage === 'Selected') {
        const alreadyRecorded = cycleData.placementRecords.some(
          (r) => r.studentName === appInState.studentName && r.jobTitle === appInState.jobTitle,
        );
        if (!alreadyRecorded) {
          nextCycles[appInState.cycle] = {
            ...cycleData,
            basePlacedStudents: cycleData.basePlacedStudents + 1,
            departments: cycleData.departments.map((d) =>
              d.code === appInState.studentBranch ? { ...d, placed: d.placed + 1 } : d,
            ),
            placementRecords: [
              {
                id: `rec-${Date.now()}`,
                studentName: appInState.studentName,
                branch: appInState.studentBranch,
                companyName: appInState.companyName,
                jobTitle: appInState.jobTitle,
                packageLpa: appInState.packageLpa,
                outcome: 'Placed (Verified)',
              },
              ...cycleData.placementRecords,
            ],
          };
        }
      }

      const nextNotifications =
        appInState.studentId === prev.student.id
          ? [
              {
                id: `not-${Date.now()}`,
                title: `Application update: ${appInState.jobTitle}`,
                message: `${appInState.companyName} updated your application status to ${stage}.`,
                timestamp: formatDateShort(),
                unread: true,
                targetScreen: 'my-applications' as ScreenId,
              },
              ...prev.notifications,
            ]
          : prev.notifications;

      return {
        ...prev,
        applications: updatedApps,
        cycles: nextCycles,
        notifications: nextNotifications,
        auditEvents: appendAudit(
          prev,
          'UPDATE_STATUS',
          `Application #${appInState.id.replace('app-', '')} → ${stage}`,
          `${appInState.studentName} (${appInState.studentRollNo}) for ${appInState.companyName} • ${appInState.jobTitle}`,
        ),
      };
    });

    showToast(`Application updated to ${stage}`);
  };

  const updateCompanyProfile = (companyId: string, updates: Partial<Company>) => {
    if (!requireActiveSession()) return;
    if (currentRole === 'recruiter' && companyId !== currentRecruiterCompanyId) {
      showToast('Access denied: Recruiters can only edit their assigned company profile.');
      return;
    }
    setState((prev) => ({
      ...prev,
      companies: prev.companies.map((c) => (c.id === companyId ? { ...c, ...updates } : c)),
    }));
    showToast('Company profile saved');
  };

  const decideCompanyApproval = (companyId: string, status: CompanyApprovalStatus) => {
    if (!requireActiveSession()) return;
    if (currentRole !== 'admin' && currentRole !== 'officer') {
      showToast('Unauthorized: Only Administrators or Placement Officers can approve companies.');
      return;
    }
    setState((prev) => {
      const target = prev.companies.find((c) => c.id === companyId);
      if (!target) return prev;
      const note = `${status} on ${formatDateShort()} by ${currentActorName}`;
      return {
        ...prev,
        companies: prev.companies.map((c) =>
          c.id === companyId ? { ...c, approvalStatus: status, approvalNote: note } : c,
        ),
        auditEvents: appendAudit(
          prev,
          status === 'Approved' ? 'APPROVE_COMPANY' : 'REJECT_COMPANY',
          target.name,
          `Approval status updated to ${status}`,
        ),
      };
    });
    showToast(`Company ${status.toLowerCase()}`);
  };

  const publishJob = (input: {
    id?: string;
    companyId: string;
    title: string;
    location: string;
    packageLpa: number | null;
    minCgpa: number;
    maxBacklogs: number;
    eligibleBranches: string[];
    deadline: string;
    description: string;
  }): { ok: boolean; message: string } => {
    if (!requireActiveSession()) {
      return { ok: false, message: 'Session expired. Please re-authenticate before publishing.' };
    }
    if (currentRole === 'recruiter' && input.companyId !== currentRecruiterCompanyId) {
      return { ok: false, message: 'Access denied: Recruiters can only publish jobs for their assigned company.' };
    }
    const company = state.companies.find((c) => c.id === input.companyId);
    if (!company) {
      return { ok: false, message: 'Selected company not found.' };
    }
    if (company.approvalStatus !== 'Approved') {
      return {
        ok: false,
        message: `${company.name} is ${company.approvalStatus}. Only approved companies can publish openings.`,
      };
    }

    const jobId = input.id || `job-${Date.now()}`;
    const shortCompanyName = company.name.replace(' Pvt. Ltd.', '');
    const newJob: JobPosting = {
      id: jobId,
      companyId: company.id,
      companyName: shortCompanyName,
      companyCode: company.shortCode,
      title: input.title.trim(),
      location: input.location.trim() || company.headquarters.split(',')[0],
      employmentType: 'Full-Time',
      packageLpa: input.packageLpa,
      minCgpa: input.minCgpa,
      maxBacklogs: input.maxBacklogs,
      eligibleBranches: input.eligibleBranches.length > 0 ? input.eligibleBranches : ['All Branches'],
      deadline: input.deadline.trim() || '20 Dec 2026',
      closingSoon: false,
      status: 'Published',
      description: input.description.trim(),
      badgeTone: 'primary',
      cycle: state.selectedCycle === '2027–28' ? '2026–27' : state.selectedCycle,
    };

    setState((prev) => {
      const exists = prev.jobs.some((j) => j.id === jobId);
      const nextJobs = exists
        ? prev.jobs.map((j) => (j.id === jobId ? newJob : j))
        : [newJob, ...prev.jobs];

      return {
        ...prev,
        jobs: nextJobs,
        notifications: [
          {
            id: `not-${Date.now()}`,
            title: `New Opening: ${newJob.title}`,
            message: `${newJob.companyName} posted ${newJob.title} (${
              newJob.packageLpa ? `INR ${newJob.packageLpa} LPA` : 'Package not disclosed'
            }).`,
            timestamp: formatDateShort(),
            unread: true,
            targetScreen: 'job-opportunities',
          },
          ...prev.notifications,
        ],
        auditEvents: appendAudit(
          prev,
          'PUBLISH_JOB',
          `${newJob.companyName} — ${newJob.title}`,
          `Min CGPA ${newJob.minCgpa}, Branches: ${newJob.eligibleBranches.join(', ')}`,
        ),
      };
    });

    showToast('Job posting published to eligible students');
    return { ok: true, message: 'Job posting published to eligible students' };
  };

  const toggleJobStatus = (jobId: string) => {
    if (!requireActiveSession()) return;
    const targetCheck = state.jobs.find((j) => j.id === jobId);
    if (!targetCheck) return;
    if (currentRole === 'recruiter' && targetCheck.companyId !== currentRecruiterCompanyId) {
      showToast('Access denied: Cannot modify openings for another company.');
      return;
    }

    setState((prev) => {
      const target = prev.jobs.find((j) => j.id === jobId);
      if (!target) return prev;
      const nextStatus = target.status === 'Published' ? 'Closed' : 'Published';
      return {
        ...prev,
        jobs: prev.jobs.map((j) => (j.id === jobId ? { ...j, status: nextStatus } : j)),
        auditEvents: appendAudit(
          prev,
          nextStatus === 'Closed' ? 'CLOSE_JOB' : 'PUBLISH_JOB',
          `${target.companyName} — ${target.title}`,
          `Job status changed from ${target.status} to ${nextStatus}`,
        ),
      };
    });
    showToast('Job status updated');
  };

  const exportPlacementCsv = (cycleFilter: string, branchFilter: string) => {
    if (!requireActiveSession()) return;
    if (currentRole !== 'officer' && currentRole !== 'admin') {
      showToast('Unauthorized: Only Placement Officers and Administrators can export institutional reports.');
      return;
    }
    const cycle = state.cycles[cycleFilter];
    const records = (cycle?.placementRecords || []).filter(
      (r) => branchFilter === 'ALL' || r.branch === branchFilter,
    );
    downloadCsv(
      `studenthelp-placement-report-${cycleFilter.replace(/[^a-zA-Z0-9]/g, '-')}.csv`,
      ['Student', 'Branch', 'Company', 'Role', 'Package (INR LPA)', 'Outcome'],
      records.map((r) => [
        r.studentName,
        r.branch,
        r.companyName,
        r.jobTitle,
        r.packageLpa !== null ? r.packageLpa.toFixed(1) : 'Not provided',
        r.outcome,
      ]),
    );
    setState((prev) => ({
      ...prev,
      auditEvents: appendAudit(
        prev,
        'EXPORT_REPORT',
        `Cycle ${cycleFilter} Placement Summary`,
        `Exported ${records.length} placement record(s) (Branch filter: ${branchFilter})`,
      ),
    }));
    showToast('Placement cycle report exported and logged in Audit Log');
  };

  const exportShortlistCsv = (jobIdFilter: string) => {
    if (!requireActiveSession()) return;
    const base =
      currentRole === 'recruiter'
        ? state.applications.filter((a) => a.companyId === currentRecruiterCompanyId)
        : state.applications;
    const rows = base.filter((a) => jobIdFilter === 'ALL' || a.jobId === jobIdFilter);
    downloadCsv(
      'studenthelp-applicants-shortlist.csv',
      ['Candidate', 'University ID', 'Branch', 'CGPA', 'Company', 'Role', 'Stage', 'Applied Date'],
      rows.map((a) => [
        a.studentName,
        a.studentRollNo,
        a.studentBranch,
        a.studentCgpa.toFixed(2),
        a.companyName,
        a.jobTitle,
        a.stage,
        a.appliedDate,
      ]),
    );
    setState((prev) => ({
      ...prev,
      auditEvents: appendAudit(
        prev,
        'EXPORT_REPORT',
        'Applicant Shortlist Export',
        `Exported ${rows.length} applicant record(s)`,
      ),
    }));
    showToast('Applicant shortlist CSV exported');
  };

  const createUser = (input: {
    name: string;
    email: string;
    role: UserRole;
    rollNo?: string;
    companyId?: string;
  }): { ok: boolean; message: string } => {
    if (!requireActiveSession()) {
      return { ok: false, message: 'Session expired. Please re-authenticate.' };
    }
    if (currentRole !== 'admin' && currentRole !== 'officer') {
      return { ok: false, message: 'Unauthorized: Only Administrators can provision accounts.' };
    }
    const emailNorm = input.email.trim().toLowerCase();
    if (state.users.some((u) => u.email.toLowerCase() === emailNorm)) {
      return { ok: false, message: 'A user with this institutional email already exists.' };
    }
    if (input.rollNo && state.users.some((u) => u.rollNo?.toLowerCase() === input.rollNo?.trim().toLowerCase())) {
      return { ok: false, message: `Duplicate student identifier (${input.rollNo}) rejected.` };
    }

    const newUser: ManagedUser = {
      id: `usr-${Date.now()}`,
      name: input.name.trim(),
      email: input.email.trim(),
      role: input.role,
      active: true,
      rollNo: input.rollNo?.trim() || undefined,
      companyId: input.companyId || undefined,
    };

    setState((prev) => ({
      ...prev,
      users: [newUser, ...prev.users],
      auditEvents: appendAudit(
        prev,
        'USER_ADMIN',
        `${newUser.name} (${newUser.email})`,
        `Created user with role ${newUser.role}`,
      ),
    }));
    showToast(`Added ${newUser.name}`);
    return { ok: true, message: `Added ${newUser.name}` };
  };

  const toggleUserActive = (userId: string) => {
    if (!requireActiveSession()) return;
    if (currentRole !== 'admin' && currentRole !== 'officer') {
      showToast('Unauthorized: Only Administrators can modify account status.');
      return;
    }
    setState((prev) => {
      const target = prev.users.find((u) => u.id === userId);
      if (!target) return prev;
      const nextActive = !target.active;
      return {
        ...prev,
        users: prev.users.map((u) => (u.id === userId ? { ...u, active: nextActive } : u)),
        auditEvents: appendAudit(
          prev,
          'USER_ADMIN',
          `${target.name} (${target.email})`,
          `Account ${nextActive ? 'activated' : 'deactivated'}`,
        ),
      };
    });
    showToast('User account state updated');
  };

  const updateUserRole = (userId: string, role: UserRole) => {
    if (!requireActiveSession()) return;
    if (currentRole !== 'admin') {
      showToast('Unauthorized: Only Administrators can assign or revoke roles.');
      return;
    }
    setState((prev) => {
      const target = prev.users.find((u) => u.id === userId);
      if (!target) return prev;
      return {
        ...prev,
        users: prev.users.map((u) => (u.id === userId ? { ...u, role } : u)),
        auditEvents: appendAudit(
          prev,
          'USER_ADMIN',
          `${target.name} (${target.email})`,
          `Role changed from ${target.role} to ${role}`,
        ),
      };
    });
    showToast('User role updated and logged');
  };

  const updateInstitutionSettings = (updates: Partial<InstitutionSettings>) => {
    if (!requireActiveSession()) return;
    if (currentRole !== 'admin' && currentRole !== 'officer') {
      showToast('Unauthorized: Only Administrators can update institutional policies.');
      return;
    }
    setState((prev) => {
      const nextSettings: InstitutionSettings = {
        ...prev.institutionSettings,
        ...updates,
      };
      return {
        ...prev,
        institutionSettings: nextSettings,
        auditEvents: appendAudit(
          prev,
          'POLICY_UPDATE',
          `${nextSettings.institutionName} (${nextSettings.institutionId})`,
          `Lock Academics=${nextSettings.lockVerifiedAcademics}, Withdrawal=${nextSettings.allowApplicationWithdrawal}, Idle Timeout=${nextSettings.sessionTimeoutMinutes}m`,
        ),
      };
    });
    showToast('Institution governance policy saved');
  };

  const markNotificationRead = (id: string) => {
    setState((prev) => ({
      ...prev,
      notifications: prev.notifications.map((n) => (n.id === id ? { ...n, unread: false } : n)),
    }));
  };

  const markAllNotificationsRead = () => {
    setState((prev) => ({
      ...prev,
      notifications: prev.notifications.map((n) => ({ ...n, unread: false })),
    }));
  };

  const publishAnnouncement = (title: string, body: string) => {
    if (!requireActiveSession()) return;
    const newAnn: Announcement = {
      id: `ann-${Date.now()}`,
      title: title.trim(),
      body: body.trim(),
      postedBy: 'Placement Cell',
      postedAt: formatDateShort(),
    };
    setState((prev) => ({
      ...prev,
      announcements: [newAnn, ...prev.announcements],
    }));
    showToast('Placement announcement published');
  };

  const resetDemoData = () => {
    localStorage.removeItem(STORAGE_KEY);
    setState(DEFAULT_PERSISTED);
    showToast('Workspace data reset to baseline');
  };

  return (
    <PlacementContext.Provider
      value={{
        ...state,
        isAuthenticated,
        sessionExpired,
        currentRole,
        currentUserEmail,
        currentActorName,
        currentRecruiterCompanyId,
        activeScreen,
        toastMessage,
        showToast,
        signIn,
        signOut,
        triggerSessionExpiry,
        reauthenticate,
        navigateTo,
        setSelectedCycle,
        evaluateEligibility,
        isJobDeadlinePassed,
        getStudentApplicationForJob,
        updateStudentProfile,
        verifyStudentAcademic,
        replaceResume,
        submitApplication,
        withdrawApplication,
        updateApplicationStage,
        updateCompanyProfile,
        decideCompanyApproval,
        publishJob,
        toggleJobStatus,
        exportPlacementCsv,
        exportShortlistCsv,
        createUser,
        toggleUserActive,
        updateUserRole,
        updateInstitutionSettings,
        markNotificationRead,
        markAllNotificationsRead,
        publishAnnouncement,
        resetDemoData,
      }}
    >
      {children}
    </PlacementContext.Provider>
  );
};

export function usePlacement(): PlacementContextValue {
  const ctx = useContext(PlacementContext);
  if (!ctx) {
    throw new Error('usePlacement must be used inside PlacementProvider');
  }
  return ctx;
}
