package com.rsvediq.repository;

import com.rsvediq.entity.ContentItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ContentItemRepository extends JpaRepository<ContentItem, Long> {
    List<ContentItem> findBySectionOrderBySortOrderAscIdAsc(String section);
    List<ContentItem> findByActiveTrueOrderBySectionAscSortOrderAscIdAsc();
    long countBySection(String section);

    @Query("select coalesce(max(c.sortOrder), 0) from ContentItem c where c.section = :section")
    int maxSortOrder(@Param("section") String section);
}
