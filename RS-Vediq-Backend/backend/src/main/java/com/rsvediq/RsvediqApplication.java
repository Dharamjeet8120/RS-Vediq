package com.rsvediq;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

// Logins are handled by our own JWT code, so Spring's demo in-memory user (and its
// "Using generated security password" message) is switched off.
@SpringBootApplication(excludeName = "org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration")
@EnableAsync
public class RsvediqApplication {

    public static void main(String[] args) {
        SpringApplication.run(RsvediqApplication.class, args);
    }
}
