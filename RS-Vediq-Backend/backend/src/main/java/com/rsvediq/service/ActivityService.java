package com.rsvediq.service;

import com.rsvediq.entity.ActivityLog;
import com.rsvediq.repository.ActivityLogRepository;
import com.rsvediq.security.AdminPrincipal;
import com.rsvediq.util.Texts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Records admin actions for the Activity page. Never breaks the main action if logging fails. */
@Service
public class ActivityService {

    private static final Logger log = LoggerFactory.getLogger(ActivityService.class);

    private final ActivityLogRepository repo;

    public ActivityService(ActivityLogRepository repo) {
        this.repo = repo;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, String entityType, Object entityId, String details) {
        try {
            ActivityLog a = new ActivityLog();
            a.setAdminEmail(currentEmail());
            a.setAction(action);
            a.setEntityType(entityType);
            a.setEntityId(entityId == null ? null : Texts.clip(String.valueOf(entityId), 60));
            a.setDetails(Texts.clip(details, 500));
            repo.save(a);
        } catch (RuntimeException e) {
            log.warn("Could not write activity log: {}", e.getMessage());
        }
    }

    public static String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AdminPrincipal p) {
            return p.email();
        }
        return "system";
    }
}
