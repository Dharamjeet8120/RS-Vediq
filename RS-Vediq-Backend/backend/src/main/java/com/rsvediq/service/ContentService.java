package com.rsvediq.service;

import com.rsvediq.dto.Dtos.ContentItemRequest;
import com.rsvediq.entity.ContentItem;
import com.rsvediq.entity.ContentSection;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.ContentItemRepository;
import com.rsvediq.util.Texts;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Repeating website blocks (cards, steps, lists, tables). */
@Service
public class ContentService {

    private final ContentItemRepository repo;
    private final ActivityService activity;

    public ContentService(ContentItemRepository repo, ActivityService activity) {
        this.repo = repo;
        this.activity = activity;
    }

    /** Section definitions with item counts, for the admin menu. */
    public List<Map<String, Object>> sections() {
        return ContentSection.ALL.stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", s.key());
            m.put("page", s.page());
            m.put("label", s.label());
            m.put("titleLabel", s.titleLabel());
            m.put("bodyLabel", s.bodyLabel());
            m.put("usesIcon", s.usesIcon());
            m.put("usesLink", s.usesLink());
            m.put("count", repo.countBySection(s.key()));
            return m;
        }).toList();
    }

    public List<ContentItem> list(String section) {
        requireSection(section);
        return repo.findBySectionOrderBySortOrderAscIdAsc(section);
    }

    @Transactional
    public ContentItem create(ContentItemRequest req) {
        ContentItem c = new ContentItem();
        apply(c, req);
        if (req.sortOrder() == null) {
            c.setSortOrder(repo.maxSortOrder(c.getSection()) + 1);
        }
        repo.save(c);
        activity.record("CREATE", "Content", c.getId(), c.getSection() + ": " + c.getTitle());
        return c;
    }

    @Transactional
    public ContentItem update(Long id, ContentItemRequest req) {
        ContentItem c = repo.findById(id).orElseThrow(() -> ApiException.notFound("Content item"));
        apply(c, req);
        activity.record("UPDATE", "Content", id, c.getSection() + ": " + c.getTitle());
        return c;
    }

    @Transactional
    public void delete(Long id) {
        ContentItem c = repo.findById(id).orElseThrow(() -> ApiException.notFound("Content item"));
        repo.delete(c);
        activity.record("DELETE", "Content", id, c.getSection() + ": " + c.getTitle());
    }

    @Transactional
    public void reorder(List<Long> ids) {
        for (int i = 0; i < ids.size(); i++) {
            int pos = i + 1;
            repo.findById(ids.get(i)).ifPresent(c -> c.setSortOrder(pos));
        }
        activity.record("REORDER", "Content", null, ids.size() + " items");
    }

    private void apply(ContentItem c, ContentItemRequest req) {
        String section = req.section().strip();
        requireSection(section);
        ContentSection def = ContentSection.ALL.stream().filter(s -> s.key().equals(section)).findFirst().orElseThrow();
        c.setSection(section);
        c.setTitle(req.title().strip());
        c.setBody(def.bodyLabel() == null ? null : Texts.clip(req.body(), 2000));
        c.setTitleHi(Texts.clip(req.titleHi(), 300));
        c.setBodyHi(def.bodyLabel() == null ? null : Texts.clip(req.bodyHi(), 3000));
        String icon = Texts.clean(req.icon());
        if (icon != null && !ContentSection.ICONS.contains(icon)) {
            throw ApiException.badRequest("Unknown icon: " + icon);
        }
        c.setIcon(def.usesIcon() ? icon : null);
        c.setLinkLabel(def.usesLink() ? Texts.clip(req.linkLabel(), 80) : null);
        String link = def.usesLink() ? Texts.clip(req.linkUrl(), 300) : null;
        if (link != null && !SettingService.SAFE_LINK.matcher(link).matches()) {
            throw ApiException.badRequest("Link must be a page like #export or a full https:// address");
        }
        c.setLinkUrl(link);
        if (req.sortOrder() != null) {
            c.setSortOrder(req.sortOrder());
        }
        if (req.active() != null) {
            c.setActive(req.active());
        }
    }

    private static void requireSection(String section) {
        if (section == null || !ContentSection.exists(section)) {
            throw ApiException.badRequest("Unknown section: " + section);
        }
    }
}
