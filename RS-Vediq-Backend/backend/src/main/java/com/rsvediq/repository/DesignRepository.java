package com.rsvediq.repository;

import com.rsvediq.entity.Design;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DesignRepository extends JpaRepository<Design, Long> {
    List<Design> findAllByOrderBySortOrderAscIdAsc();
    List<Design> findByDesignGroupIdOrderBySortOrderAscIdAsc(Long groupId);
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    long countByDesignGroupId(Long groupId);
    long countByActiveTrue();

    @Query("select d from Design d join fetch d.designGroup g where d.active = true and g.active = true order by g.sortOrder, g.id, d.sortOrder, d.id")
    List<Design> findPublic();

    @Query("select coalesce(max(d.sortOrder), 0) from Design d")
    int maxSortOrder();

    @Query("select d.code from Design d")
    List<String> findAllCodes();
}
