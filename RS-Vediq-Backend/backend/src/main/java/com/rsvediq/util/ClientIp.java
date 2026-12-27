package com.rsvediq.util;

import jakarta.servlet.http.HttpServletRequest;

/** Real visitor IP behind Render / Vercel / Cloudflare proxies. */
public final class ClientIp {

    private ClientIp() {
    }

    public static String of(HttpServletRequest request) {
        String cf = request.getHeader("CF-Connecting-IP");
        if (cf != null && !cf.isBlank()) {
            return cf.strip();
        }
        String fwd = request.getHeader("X-Forwarded-For");
        if (fwd != null && !fwd.isBlank()) {
            return fwd.split(",")[0].strip();
        }
        return request.getRemoteAddr();
    }
}
