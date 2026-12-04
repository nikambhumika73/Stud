package com.studenthelp.backend.student;

import com.studenthelp.backend.common.ApiResponse;
import com.studenthelp.backend.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<StudentService.StudentProfileWithResumeDto> getMyProfile(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(studentService.getMyProfile(principal));
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<StudentService.StudentProfileDto> updateMyProfile(
            @Valid @RequestBody StudentService.UpdateStudentProfileRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(studentService.updateMyProfile(request, principal), "Profile details saved");
    }

    @PostMapping(value = "/me/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<StudentService.ResumeRecordDto> uploadResume(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        StudentService.ResumeRecordDto uploaded = studentService.uploadResume(file, principal);
        return ApiResponse.ok(uploaded, "Uploaded " + uploaded.fileName() + " successfully");
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public ApiResponse<List<StudentService.StudentProfileDto>> listStudents(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) Boolean verified
    ) {
        return ApiResponse.ok(studentService.listStudents(search, branch, verified));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'OFFICER', 'ADMIN', 'RECRUITER')")
    public ApiResponse<StudentService.StudentProfileDto> getStudent(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(studentService.getProfileById(id, principal));
    }

    @PatchMapping("/{id}/verify")
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public ApiResponse<StudentService.StudentProfileDto> verifyAcademic(
            @PathVariable String id,
            @Valid @RequestBody StudentService.VerifyAcademicRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(
                studentService.verifyAcademic(id, request, principal),
                "Student academic record updated and logged"
        );
    }

    @GetMapping("/{id}/resume")
    @PreAuthorize("hasAnyRole('STUDENT', 'OFFICER', 'ADMIN', 'RECRUITER')")
    public ResponseEntity<byte[]> downloadResume(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        StudentService.ResumeDownload download = studentService.downloadResume(id, principal);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(download.fileName(), StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(download.content());
    }
}
