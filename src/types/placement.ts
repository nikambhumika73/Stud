export type UserRole = 'student' | 'officer' | 'recruiter' | 'admin';

export type ScreenId =
  | 'sign-in'
  | 'student-dashboard'
  | 'student-profile'
  | 'resume-manager'
  | 'job-opportunities'
  | 'my-applications'
  | 'placement-dashboard'
  | 'company-workspace'
  | 'job-editor'
  | 'applicant-management'
  | 'placement-reports'
  | 'user-administration'
  | 'audit-log';

export type ApplicationStage = 'Applied' | 'Shortlisted' | 'Selected' | 'Rejected';

export type CompanyApprovalStatus = 'Approved' | 'Pending' | 'Rejected';

export type JobStatus = 'Published' | 'Closed';

export interface StudentProfile {
  id: string;
  rollNo: string;
  fullName: string;
  email: string;
  phone: string;
  branch: string;
  branchFull: string;
  cgpa: number;
  activeBacklogs: number;
  graduationYear: string;
  verified: boolean;
  verifiedBy: string;
  skills: string[];
}

export interface ResumeRecord {
  fileName: string;
  sizeLabel: string;
  uploadedAt: string;
  previewUrl?: string;
}

export interface Company {
  id: string;
  name: string;
  shortCode: string;
  industry: string;
  headquarters: string;
  primaryRecruiter: string;
  recruiterEmail: string;
  approvalStatus: CompanyApprovalStatus;
  approvalNote: string;
  submittedAt: string;
}

export interface JobPosting {
  id: string;
  companyId: string;
  companyName: string;
  companyCode: string;
  title: string;
  location: string;
  employmentType: string;
  packageLpa: number | null;
  minCgpa: number;
  maxBacklogs: number;
  eligibleBranches: string[];
  deadline: string;
  closingSoon: boolean;
  status: JobStatus;
  description: string;
  badgeTone: 'primary' | 'secondary' | 'neutral';
  cycle: string;
}

export interface ApplicationStatusEntry {
  stage: ApplicationStage;
  actor: string;
  timestamp: string;
  note?: string;
}

export interface Application {
  id: string;
  jobId: string;
  studentId: string;
  studentName: string;
  studentRollNo: string;
  studentCgpa: number;
  studentBranch: string;
  resumeFileName: string;
  companyId: string;
  companyName: string;
  jobTitle: string;
  location: string;
  packageLpa: number | null;
  appliedDate: string;
  stage: ApplicationStage;
  statusNote: string;
  history: ApplicationStatusEntry[];
  cycle: string;
}

export interface ManagedUser {
  id: string;
  name: string;
  email: string;
  role: UserRole;
  active: boolean;
  companyId?: string;
  rollNo?: string;
}

export interface AuditEvent {
  id: string;
  timestamp: string;
  actor: string;
  action:
    | 'UPDATE_STATUS'
    | 'APPROVE_COMPANY'
    | 'REJECT_COMPANY'
    | 'EXPORT_REPORT'
    | 'PUBLISH_JOB'
    | 'CLOSE_JOB'
    | 'VERIFY_STUDENT'
    | 'USER_ADMIN'
    | 'UPLOAD_RESUME'
    | 'SUBMIT_APPLICATION'
    | 'WITHDRAW_APPLICATION'
    | 'POLICY_UPDATE';
  targetRecord: string;
  details: string;
}

export interface InstitutionSettings {
  institutionId: string;
  institutionName: string;
  planTier: 'Pilot' | 'Standard Campus' | 'Enterprise Multi-Campus';
  lockVerifiedAcademics: boolean;
  allowApplicationWithdrawal: boolean;
  sessionTimeoutMinutes: number;
  placementDenominatorRule: string;
}

export interface PlacementNotification {
  id: string;
  title: string;
  message: string;
  timestamp: string;
  unread: boolean;
  targetScreen?: ScreenId;
}

export interface Announcement {
  id: string;
  title: string;
  body: string;
  postedBy: string;
  postedAt: string;
}

export interface CycleMetrics {
  cycle: string;
  eligibleStudents: number;
  baseApprovedCompanies: number;
  baseActiveJobs: number;
  basePlacedStudents: number;
  avgPackageLpa: number;
  highestPackageLpa: number;
  departments: Array<{
    name: string;
    code: string;
    placed: number;
    total: number;
    tone: 'primary' | 'secondary';
  }>;
  placementRecords: Array<{
    id: string;
    studentName: string;
    branch: string;
    companyName: string;
    jobTitle: string;
    packageLpa: number | null;
    outcome: string;
  }>;
}
