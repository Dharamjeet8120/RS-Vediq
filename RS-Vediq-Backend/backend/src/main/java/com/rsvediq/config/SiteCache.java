package com.rsvediq.config;

import com.rsvediq.service.PublicSiteService;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Keeps the public website payload in memory. Any change made in the admin
 * panel clears it (see {@link WebConfig}), so visitors see changes at once
 * while normal page views cost no database queries.
 */
@Component
public class SiteCache {

    private final PublicSiteService site;
    private final AtomicLong version = new AtomicLong(System.currentTimeMillis());
    private volatile Map<String, Object> cached;
    private volatile long cachedVersion = -1;

    public SiteCache(PublicSiteService site) {
        this.site = site;
    }

    public Map<String, Object> get() {
        long v = version.get();
        Map<String, Object> c = cached;
        if (c == null || cachedVersion != v) {
            c = site.site();
            cached = c;
            cachedVersion = v;
        }
        return c;
    }

    /** ETag for browsers: changes whenever content changes. */
    public String etag() {
        return "\"site-" + version.get() + "\"";
    }

    public void invalidate() {
        version.incrementAndGet();
    }
}
