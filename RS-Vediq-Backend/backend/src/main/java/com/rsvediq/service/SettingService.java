package com.rsvediq.service;

import com.rsvediq.entity.SiteSetting;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.SiteSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Website texts and settings (key -> value), edited page by page in the admin panel. */
@Service
public class SettingService {

    /** Links may only point to a page section (#contact) or a web address. */
    public static final Pattern SAFE_LINK = Pattern.compile("^(#[\\w-]*|https?://[^\\s\"'<>]+)$");

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final SiteSettingRepository repo;
    private final ActivityService activity;

    public SettingService(SiteSettingRepository repo, ActivityService activity) {
        this.repo = repo;
        this.activity = activity;
    }

    /** Everything the admin can edit (internal "System" rows are left out). */
    public List<SiteSetting> all() {
        return repo.findAllByOrderByGroupNameAscSortOrderAsc().stream()
                .filter(s -> !com.rsvediq.config.SettingDefaults.SYSTEM_GROUP.equals(s.getGroupName())).toList();
    }

    /** Only settings meant for visitors (never notification email etc.). */
    public Map<String, String> publicValues() {
        Map<String, String> map = new LinkedHashMap<>();
        repo.findByPublicVisibleTrue().forEach(s -> map.put(s.getKey(), s.getValue() == null ? "" : s.getValue()));
        return map;
    }

    public String value(String key, String fallback) {
        return repo.findById(key).map(SiteSetting::getValue).filter(v -> !v.isBlank()).orElse(fallback);
    }

    /** Saves many values at once; unknown keys are rejected so typos never create junk rows. */
    @Transactional
    public List<SiteSetting> update(Map<String, String> values) {
        return update(values, null);
    }

    /** Hindi texts for the website language switch (only TEXT / TEXTAREA / LINES settings). */
    public Map<String, String> publicValuesHi() {
        Map<String, String> map = new LinkedHashMap<>();
        repo.findByPublicVisibleTrue().forEach(s -> {
            if (s.getValueHi() != null && !s.getValueHi().isBlank()) {
                map.put(s.getKey(), s.getValueHi());
            }
        });
        return map;
    }

    @Transactional
    public List<SiteSetting> update(Map<String, String> values, Map<String, String> valuesHi) {
        if (valuesHi != null) {
            List<String> changedHi = new ArrayList<>();
            for (Map.Entry<String, String> e : valuesHi.entrySet()) {
                SiteSetting s = repo.findById(e.getKey())
                        .filter(x -> !com.rsvediq.config.SettingDefaults.SYSTEM_GROUP.equals(x.getGroupName()))
                        .orElseThrow(() -> ApiException.badRequest("Unknown setting: " + e.getKey()));
                if (!List.of("TEXT", "TEXTAREA", "LINES").contains(s.getInputType())) {
                    continue;
                }
                String v = e.getValue() == null ? "" : e.getValue().replace("\r\n", "\n").strip();
                if (v.length() > 20000) {
                    throw ApiException.badRequest(s.getLabel() + " (Hindi) is too long");
                }
                if (!v.equals(s.getValueHi() == null ? "" : s.getValueHi())) {
                    s.setValueHi(v.isEmpty() ? null : v);
                    changedHi.add(s.getLabel());
                }
            }
            if (!changedHi.isEmpty()) {
                activity.record("UPDATE", "Settings (Hindi)", null, String.join(", ", changedHi));
            }
        }
        return updateEnglish(values);
    }

    private List<SiteSetting> updateEnglish(Map<String, String> values) {
        List<String> changed = new ArrayList<>();
        for (Map.Entry<String, String> e : values.entrySet()) {
            SiteSetting s = repo.findById(e.getKey())
                    .filter(x -> !com.rsvediq.config.SettingDefaults.SYSTEM_GROUP.equals(x.getGroupName()))
                    .orElseThrow(() -> ApiException.badRequest("Unknown setting: " + e.getKey()));
            String v = e.getValue() == null ? "" : e.getValue().replace("\r\n", "\n").strip();
            if (v.length() > 20000) {
                throw ApiException.badRequest(s.getLabel() + " is too long");
            }
            if ("EMAIL".equals(s.getInputType()) && !v.isEmpty()) {
                for (String part : v.split("[,;\\s]+")) {
                    if (!part.isBlank() && !EMAIL.matcher(part).matches()) {
                        throw ApiException.badRequest(s.getLabel() + ": '" + part + "' is not a valid email");
                    }
                }
            }
            boolean isLink = s.getKey().startsWith("social.") || s.getKey().endsWith(".link");
            if (isLink && !v.isEmpty() && !SAFE_LINK.matcher(v).matches()) {
                throw ApiException.badRequest(s.getLabel() + ": enter a full link starting with https:// (or a page like #contact)");
            }
            if ("SEO".equals(s.getGroupName()) && s.getKey().equals("seo.ga_id") && !v.isEmpty() && !v.matches("G-[A-Z0-9]{4,20}")) {
                throw ApiException.badRequest("Google Analytics ID should look like G-ABC123XYZ");
            }
            if ("BOOLEAN".equals(s.getInputType()) && !v.equals("true") && !v.equals("false")) {
                v = "false";
            }
            if (!v.equals(s.getValue() == null ? "" : s.getValue())) {
                s.setValue(v);
                changed.add(s.getLabel());
            }
        }
        if (!changed.isEmpty()) {
            activity.record("UPDATE", "Settings", null, String.join(", ", changed));
        }
        return all();
    }
}
