package com.rsvediq.controller;

import com.rsvediq.dto.Dtos.ContentItemRequest;
import com.rsvediq.dto.Dtos.ReorderRequest;
import com.rsvediq.dto.Dtos.SettingsUpdateRequest;
import com.rsvediq.entity.ContentItem;
import com.rsvediq.entity.ContentSection;
import com.rsvediq.entity.SiteSetting;
import com.rsvediq.service.ContentService;
import com.rsvediq.service.SettingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Page texts (settings) and repeating page blocks (content items). */
@RestController
@RequestMapping("/api/admin")
public class AdminContentController {

    private final ContentService content;
    private final SettingService settings;

    public AdminContentController(ContentService content, SettingService settings) {
        this.content = content;
        this.settings = settings;
    }

    @GetMapping("/settings")
    public List<SiteSetting> settings() {
        return settings.all();
    }

    @PutMapping("/settings")
    public List<SiteSetting> saveSettings(@Valid @RequestBody SettingsUpdateRequest req) {
        return settings.update(req.values(), req.valuesHi());
    }

    @GetMapping("/content/sections")
    public Map<String, Object> sections() {
        return Map.of("sections", content.sections(), "icons", ContentSection.ICONS);
    }

    @GetMapping("/content")
    public List<ContentItem> list(@RequestParam String section) {
        return content.list(section);
    }

    @PostMapping("/content")
    @ResponseStatus(HttpStatus.CREATED)
    public ContentItem create(@Valid @RequestBody ContentItemRequest req) {
        return content.create(req);
    }

    @PutMapping("/content/{id}")
    public ContentItem update(@PathVariable Long id, @Valid @RequestBody ContentItemRequest req) {
        return content.update(id, req);
    }

    @DeleteMapping("/content/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        content.delete(id);
    }

    @PutMapping("/content/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorder(@Valid @RequestBody ReorderRequest req) {
        content.reorder(req.ids());
    }
}
