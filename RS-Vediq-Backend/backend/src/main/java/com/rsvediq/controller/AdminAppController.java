package com.rsvediq.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The admin panel is a React app with its own addresses (/admin/enquiries, /admin/products …).
 * Opening or refreshing any of them returns the admin page; the app then shows the right screen.
 * Files (/admin/index.html, /assets/…) are not matched because the pattern has no dot.
 */
@Controller
public class AdminAppController {

    @GetMapping({"/admin/{page:[\\w-]+}", "/admin/{page:[\\w-]+}/{rest:[\\w-]+}"})
    public String adminPage() {
        return "forward:/admin/index.html";
    }
}
