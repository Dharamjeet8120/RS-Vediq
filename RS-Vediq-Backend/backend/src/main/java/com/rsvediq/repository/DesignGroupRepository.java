package com.rsvediq.repository;

import com.rsvediq.entity.DesignGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DesignGroupRepository extends JpaRepository<DesignGroup, Long> {
    List<DesignGroup> findAllByOrderBySortOrderAscIdAsc();
    List<DesignGroup> findByActiveTrueOrderBySortOrderAscIdAsc();
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, Long id);
}
