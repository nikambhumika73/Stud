package com.studenthelp.backend.student;

public interface RecruiterResumeAccessPolicy {
    boolean canRecruiterAccessStudentResume(String institutionId, String companyId, String studentId);
}
