package com.studenthelp.backend.iam;

public interface StudentProvisioner {
    void ensureProfileForUser(String userId, String institutionId, String name, String email, String rollNo);
}
