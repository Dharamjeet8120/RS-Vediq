package com.rsvediq.security;

import com.rsvediq.entity.AdminRole;

/** The logged-in admin, available to controllers via @AuthenticationPrincipal. */
public record AdminPrincipal(Long id, String email, String name, AdminRole role) {

    public boolean isSuperAdmin() {
        return role == AdminRole.SUPER_ADMIN;
    }
}
