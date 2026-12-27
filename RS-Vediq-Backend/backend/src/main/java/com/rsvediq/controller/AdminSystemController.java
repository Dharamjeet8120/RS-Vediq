package com.rsvediq.controller;

import com.rsvediq.dto.Dtos.AdminUserRequest;
import com.rsvediq.dto.Views.AdminUserView;
import com.rsvediq.dto.Views.PageView;
import com.rsvediq.entity.ActivityLog;
import com.rsvediq.repository.ActivityLogRepository;
import com.rsvediq.security.AdminPrincipal;
import com.rsvediq.service.AdminUserService;
import com.rsvediq.service.DashboardService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Dashboard, activity log and admin user management. */
@RestController
@RequestMapping("/api/admin")
public class AdminSystemController {

    private final DashboardService dashboard;
    private final ActivityLogRepository activity;
    private final AdminUserService users;

    public AdminSystemController(DashboardService dashboard, ActivityLogRepository activity, AdminUserService users) {
        this.dashboard = dashboard;
        this.activity = activity;
        this.users = users;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return dashboard.summary();
    }

    @GetMapping("/activity")
    public PageView<ActivityLog> activity(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "50") int size) {
        return PageView.of(activity.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200))), a -> a);
    }

    // ---- admin users (SUPER_ADMIN only, enforced in SecurityConfig) ----

    @GetMapping("/users")
    public List<AdminUserView> users() {
        return users.list();
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminUserView create(@Valid @RequestBody AdminUserRequest req) {
        return users.create(req);
    }

    @PutMapping("/users/{id}")
    public AdminUserView update(@PathVariable Long id, @Valid @RequestBody AdminUserRequest req,
                                @AuthenticationPrincipal AdminPrincipal me) {
        return users.update(id, req, me);
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AdminPrincipal me) {
        users.delete(id, me);
    }
}
