package com.rsvediq.repository;

import com.rsvediq.entity.SiteSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SiteSettingRepository extends JpaRepository<SiteSetting, String> {
    List<SiteSetting> findAllByOrderByGroupNameAscSortOrderAsc();
    List<SiteSetting> findByPublicVisibleTrue();
}
