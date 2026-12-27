package com.rsvediq.repository;

import com.rsvediq.entity.PageStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

public interface PageStatRepository extends JpaRepository<PageStat, Long> {

    /** One atomic "+1" (works on MySQL and TiDB). */
    @Modifying
    @Transactional
    @Query(value = "INSERT INTO page_stats (stat_day, page, views) VALUES (:day, :page, 1) "
            + "ON DUPLICATE KEY UPDATE views = views + 1", nativeQuery = true)
    int hit(@Param("day") LocalDate day, @Param("page") String page);

    List<PageStat> findByDayGreaterThanEqual(LocalDate from);
}
