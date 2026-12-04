package com.studenthelp.backend.student;

public interface ResumeStoragePort {
    String store(String institutionId, String studentId, String fileId, byte[] content);

    byte[] load(String storageKey);
}
