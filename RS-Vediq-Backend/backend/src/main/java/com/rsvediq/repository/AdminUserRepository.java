package com.rsvediq.repository;

import com.rsvediq.entity.AdminRole;
import com.rsvediq.entity.AdminUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {
    Optional<AdminUser> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByRoleAndActiveTrue(AdminRole role);
    List<AdminUser> findAllByOrderByCreatedAtAsc();
}
