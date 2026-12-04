package com.studenthelp.backend.student;

import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.config.AppProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class LocalDiskResumeStorageAdapter implements ResumeStoragePort {

    private final Path rootDir;

    public LocalDiskResumeStorageAdapter(AppProperties properties) {
        this.rootDir = Path.of(properties.getStorage().getResumeDir()).toAbsolutePath().normalize();
    }

    @Override
    public String store(String institutionId, String studentId, String fileId, byte[] content) {
        String key = sanitizeSegment(institutionId) + "/" + sanitizeSegment(studentId) + "/" + sanitizeSegment(fileId) + ".pdf";
        Path target = resolveSafe(key);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content);
            return key;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist resume file", ex);
        }
    }

    @Override
    public byte[] load(String storageKey) {
        Path target = resolveSafe(storageKey);
        if (!Files.exists(target)) {
            throw DomainException.notFound("Resume file is not available in storage.");
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read resume file", ex);
        }
    }

    private Path resolveSafe(String key) {
        Path resolved = rootDir.resolve(key).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw DomainException.forbidden("Invalid storage path.");
        }
        return resolved;
    }

    private String sanitizeSegment(String value) {
        return value.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
