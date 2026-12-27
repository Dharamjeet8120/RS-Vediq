package com.rsvediq.security;

import com.rsvediq.exception.ApiException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Blocks password guessing: 5 wrong attempts per IP + email lock it for 15 minutes. */
@Component
public class LoginRateLimiter {

    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK = Duration.ofMinutes(15);

    private record Attempts(int count, Instant first) {
    }

    private final Map<String, Attempts> failures = new ConcurrentHashMap<>();

    public void check(String ip, String email) {
        Attempts a = failures.get(key(ip, email));
        if (a == null) {
            return;
        }
        if (a.first().plus(LOCK).isBefore(Instant.now())) {
            failures.remove(key(ip, email));
            return;
        }
        if (a.count() >= MAX_FAILURES) {
            long mins = Math.max(1, Duration.between(Instant.now(), a.first().plus(LOCK)).toMinutes());
            throw ApiException.tooMany("Too many wrong attempts. Try again in " + mins + " minute(s).");
        }
    }

    public void failed(String ip, String email) {
        failures.merge(key(ip, email), new Attempts(1, Instant.now()),
                (old, n) -> old.first().plus(LOCK).isBefore(Instant.now()) ? n : new Attempts(old.count() + 1, old.first()));
        if (failures.size() > 10_000) {
            failures.clear();
        }
    }

    public void succeeded(String ip, String email) {
        failures.remove(key(ip, email));
    }

    private static String key(String ip, String email) {
        return ip + "|" + (email == null ? "" : email.toLowerCase());
    }
}
