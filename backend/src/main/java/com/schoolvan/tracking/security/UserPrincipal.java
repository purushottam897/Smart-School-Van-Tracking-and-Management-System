package com.schoolvan.tracking.security;

import com.schoolvan.tracking.entity.Enums.Role;
import com.schoolvan.tracking.entity.Enums.UserStatus;
import com.schoolvan.tracking.entity.User;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class UserPrincipal implements UserDetails {
    private final Long userId;
    private final String email;
    private final String passwordHash;
    private final Role role;
    private final UserStatus status;
    private final Instant lockedUntil;

    public UserPrincipal(User user) {
        this.userId = user.getId();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
        this.status = user.getStatus();
        this.lockedUntil = user.getLockedUntil();
    }

    public Long getUserId() { return userId; }
    public Role getRole() { return role; }
    public UserStatus getStatus() { return status; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isAccountNonLocked() {
        if (status == UserStatus.LOCKED) {
            return lockedUntil != null && lockedUntil.isBefore(Instant.now());
        }
        return true;
    }

    @Override
    public boolean isEnabled() {
        return status == UserStatus.ACTIVE || (status == UserStatus.LOCKED && isAccountNonLocked());
    }
}
