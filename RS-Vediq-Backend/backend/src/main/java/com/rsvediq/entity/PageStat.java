package com.rsvediq.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;

/**
 * Website page views, counted per day and page. No cookies and no personal
 * data are stored — just "home was opened 37 times on 9 Dec".
 */
@Entity
@Table(name = "page_stats", uniqueConstraints = @UniqueConstraint(name = "uk_page_stats_day_page", columnNames = {"stat_day", "page"}))
public class PageStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stat_day", nullable = false)
    private LocalDate day;

    @Column(nullable = false, length = 40)
    private String page;

    @Column(nullable = false)
    private long views;

    public Long getId() { return id; }
    public LocalDate getDay() { return day; }
    public String getPage() { return page; }
    public long getViews() { return views; }
}
