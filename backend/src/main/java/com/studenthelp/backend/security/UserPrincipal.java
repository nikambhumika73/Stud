package com.studenthelp.backend.security;

import com.studenthelp.backend.iam.UserRole;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class UserPrincipal implements UserDetails {

    private final String userId;
    private final String institutionId;
    private final String name;
    private final String email;
    private final UserRole role;
    private final String companyId;
    private final String rollNo;
    private final boolean active;
    private final String tokenId;
    private final long issuedAtEpochSec;

    public UserPrincipal(
            String userId,
            String institutionId,
            String name,
            String email,
            UserRole role,
            String companyId,
            String rollNo,
            boolean active,
            String tokenId,
            long issuedAtEpochSec
    ) {
        this.userId = userId;
        this.institutionId = institutionId;
        this.name = name;
        this.email = email;
        this.role = role;
        this.companyId = companyId;
        this.rollNo = rollNo;
        this.active = active;
        this.tokenId = tokenId;
        this.issuedAtEpochSec = issuedAtEpochSec;
    }

    public static UserPrincipal current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            return null;
        }
        return principal;
    }

    public String getUserId() {
        return userId;
    }

    public String getInstitutionId() {
        return institutionId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getRollNo() {
        return rollNo;
    }

    public boolean isActive() {
        return active;
    }

    public String getTokenId() {
        return tokenId;
    }

    public long getIssuedAtEpochSec() {
        return issuedAtEpochSec;
    }

    public String actorLabel() {
        if (role == UserRole.ADMIN) {
            return name;
        }
        String suffix = switch (role) {
            case STUDENT -> "Student";
            case OFFICER -> "Officer";
            case RECRUITER -> "Recruiter";
            case ADMIN -> "Admin";
        };
        return name + " (" + suffix + ")";
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.authority()));
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
