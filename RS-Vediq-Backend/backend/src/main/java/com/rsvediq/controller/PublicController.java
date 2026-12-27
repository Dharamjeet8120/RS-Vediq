package com.rsvediq.controller;

import com.rsvediq.config.SiteCache;
import com.rsvediq.dto.Dtos.EnquiryRequest;
import com.rsvediq.entity.Enquiry;
import com.rsvediq.service.AnalyticsService;
import com.rsvediq.service.EnquiryService;
import com.rsvediq.util.ClientIp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** API used by the public website (no login). */
@RestController
public class PublicController {

    private final SiteCache cache;
    private final EnquiryService enquiries;
    private final AnalyticsService analytics;

    public PublicController(SiteCache cache, EnquiryService enquiries, AnalyticsService analytics) {
        this.cache = cache;
        this.enquiries = enquiries;
        this.analytics = analytics;
    }

    /** Page-view counter used by the website (sendBeacon, no cookies). */
    @PostMapping("/api/public/track")
    public ResponseEntity<Void> track(@RequestParam String page, HttpServletRequest http) {
        analytics.hit(page, http.getHeader("User-Agent"));
        return ResponseEntity.noContent().build();
    }

    /** All website content in one response. */
    @GetMapping("/api/public/site")
    public ResponseEntity<Map<String, Object>> site(@RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch) {
        String etag = cache.etag();
        CacheControl cc = CacheControl.maxAge(30, TimeUnit.SECONDS).cachePublic().mustRevalidate();
        if (etag.equals(ifNoneMatch)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).eTag(etag).cacheControl(cc).build();
        }
        return ResponseEntity.ok().eTag(etag).cacheControl(cc).body(cache.get());
    }

    @PostMapping("/api/public/enquiries")
    public ResponseEntity<Map<String, Object>> enquiry(@Valid @RequestBody EnquiryRequest req, HttpServletRequest http) {
        Enquiry e = enquiries.submit(req, ClientIp.of(http), http.getHeader("User-Agent"));
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "ok", true,
                "reference", "ENQ-" + (1000 + (e.getId() == null ? 0 : e.getId())),
                "message", "Thank you! We have received your enquiry and will reply soon."));
    }

    /** For uptime monitors (e.g. cron-job.org) to keep the free server awake. */
    @GetMapping("/api/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "time", LocalDateTime.now().toString());
    }
}
