package com.rsvediq.service;

import com.rsvediq.dto.Dtos.AdminUserRequest;
import com.rsvediq.dto.Views.AdminUserView;
import com.rsvediq.entity.AdminRole;
import com.rsvediq.entity.AdminUser;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.AdminUserRepository;
import com.rsvediq.security.AdminPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Main admin (SUPER_ADMIN) adds, edits and switches off other admin accounts. */
@Service
public class AdminUserService {

    private final AdminUserRepository repo;
    private final PasswordEncoder encoder;
    private final ActivityService activity;

    public AdminUserService(AdminUserRepository repo, PasswordEncoder encoder, ActivityService activity) {
        this.repo = repo;
        this.encoder = encoder;
        this.activity = activity;
    }

    public List<AdminUserView> list() {
        return repo.findAllByOrderByCreatedAtAsc().stream().map(AdminUserView::of).toList();
    }

    @Transactional
    public AdminUserView create(AdminUserRequest req) {
        String email = req.email().strip().toLowerCase();
        if (repo.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An admin with this email already exists");
        }
        if (req.password() == null || req.password().isBlank()) {
            throw ApiException.badRequest("Set a password for the new admin");
        }
        checkStrength(req.password());
        AdminUser u = new AdminUser();
        u.setName(req.name().strip());
        u.setEmail(email);
        u.setRole(req.role());
        u.setActive(req.active() == null || req.active());
        u.setPasswordHash(encoder.encode(req.password()));
        repo.save(u);
        activity.record("CREATE", "Admin", u.getId(), email + " (" + u.getRole() + ")");
        return AdminUserView.of(u);
    }

    @Transactional
    public AdminUserView update(Long id, AdminUserRequest req, AdminPrincipal me) {
        AdminUser u = repo.findById(id).orElseThrow(() -> ApiException.notFound("Admin"));
        String email = req.email().strip().toLowerCase();
        repo.findByEmailIgnoreCase(email).filter(o -> !o.getId().equals(id)).ifPresent(o -> {
            throw ApiException.conflict("Another admin already uses this email");
        });
        boolean active = req.active() == null || req.active();
        if (u.getId().equals(me.id()) && (!active || req.role() != AdminRole.SUPER_ADMIN)) {
            throw ApiException.badRequest("You cannot switch off or downgrade your own account");
        }
        boolean losesSuper = u.getRole() == AdminRole.SUPER_ADMIN && u.isActive()
                && (req.role() != AdminRole.SUPER_ADMIN || !active);
        if (losesSuper && repo.countByRoleAndActiveTrue(AdminRole.SUPER_ADMIN) <= 1) {
            throw ApiException.badRequest("At least one active main admin (SUPER_ADMIN) is required");
        }
        boolean logout = !active && u.isActive();
        u.setName(req.name().strip());
        u.setEmail(email);
        u.setRole(req.role());
        u.setActive(active);
        if (req.password() != null && !req.password().isBlank()) {
            checkStrength(req.password());
            u.setPasswordHash(encoder.encode(req.password()));
            logout = true;
            if (!u.getId().equals(me.id())) {
                // lost phone? a new password from the main admin also resets 2-step login
                u.setTotpEnabled(false);
                u.setTotpSecret(null);
            }
        }
        if (logout) {
            u.setTokenVersion(u.getTokenVersion() + 1);
        }
        activity.record("UPDATE", "Admin", u.getId(), email + " (" + u.getRole() + (active ? "" : ", off") + ")");
        return AdminUserView.of(u);
    }

    @Transactional
    public void delete(Long id, AdminPrincipal me) {
        AdminUser u = repo.findById(id).orElseThrow(() -> ApiException.notFound("Admin"));
        if (u.getId().equals(me.id())) {
            throw ApiException.badRequest("You cannot delete your own account");
        }
        if (u.getRole() == AdminRole.SUPER_ADMIN && u.isActive()
                && repo.countByRoleAndActiveTrue(AdminRole.SUPER_ADMIN) <= 1) {
            throw ApiException.badRequest("At least one active main admin (SUPER_ADMIN) is required");
        }
        repo.delete(u);
        activity.record("DELETE", "Admin", id, u.getEmail());
    }

    static void checkStrength(String password) {
        if (password.length() < 8) {
            throw ApiException.badRequest("Password must be at least 8 characters");
        }
        if (password.length() > 72) {
            throw ApiException.badRequest("Password can be at most 72 characters");
        }
        boolean letter = password.chars().anyMatch(Character::isLetter);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        if (!letter || !digit) {
            throw ApiException.badRequest("Password must contain letters and numbers");
        }
    }
}
