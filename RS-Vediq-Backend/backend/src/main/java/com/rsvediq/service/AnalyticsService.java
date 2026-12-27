package com.rsvediq.service;

import com.rsvediq.entity.PageStat;
import com.rsvediq.repository.PageStatRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Privacy-friendly visit counter for the dashboard (no cookies, no IP stored). */
@Service
public class AnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsService.class);
    private static final Set<String> PAGES = Set.of("home", "products", "wholesale", "export", "oem", "about", "contact");
    private static final Pattern BOT = Pattern.compile("(?i)bot|crawl|spider|slurp|preview|monitor|uptime|curl|wget|python|headless|lighthouse");

    private final PageStatRepository repo;

    public AnalyticsService(PageStatRepository repo) {
        this.repo = repo;
    }

    public void hit(String page, String userAgent) {
        if (page == null || !PAGES.contains(page) || userAgent == null || BOT.matcher(userAgent).find()) {
            return;
        }
        try {
            repo.hit(LocalDate.now(), page);
        } catch (RuntimeException e) {
            log.debug("Could not count page view: {}", e.getMessage());
        }
    }

    /** Views per day (30 days, zero-filled), top pages and totals. */
    public Map<String, Object> summary() {
        LocalDate start = LocalDate.now().minusDays(29);
        List<PageStat> rows = repo.findByDayGreaterThanEqual(start);
        Map<LocalDate, Long> perDay = rows.stream()
                .collect(Collectors.groupingBy(PageStat::getDay, TreeMap::new, Collectors.summingLong(PageStat::getViews)));
        List<Map<String, Object>> daily = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            LocalDate d = start.plusDays(i);
            daily.add(Map.of("date", d.toString(), "count", perDay.getOrDefault(d, 0L)));
        }
        long last7 = rows.stream().filter(r -> !r.getDay().isBefore(LocalDate.now().minusDays(6))).mapToLong(PageStat::getViews).sum();
        long total30 = rows.stream().mapToLong(PageStat::getViews).sum();
        List<Map<String, Object>> pages = rows.stream()
                .collect(Collectors.groupingBy(PageStat::getPage, Collectors.summingLong(PageStat::getViews)))
                .entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> Map.<String, Object>of("label", e.getKey(), "count", e.getValue())).toList();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("viewsDaily", daily);
        m.put("views7Days", last7);
        m.put("views30Days", total30);
        m.put("topPages", pages);
        return m;
    }
}
