package com.rsvediq.service;

import com.rsvediq.entity.ContentItem;
import com.rsvediq.entity.Design;
import com.rsvediq.repository.CategoryRepository;
import com.rsvediq.repository.ContentItemRepository;
import com.rsvediq.repository.DesignRepository;
import com.rsvediq.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything the public website needs in ONE request: texts, blocks,
 * filters, products and the design catalogue (only items switched on).
 */
@Service
public class PublicSiteService {

    private final SettingService settings;
    private final ContentItemRepository content;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final DesignRepository designs;
    private final PostService posts;

    public PublicSiteService(SettingService settings, ContentItemRepository content, CategoryRepository categories,
                             ProductRepository products, DesignRepository designs, PostService posts) {
        this.posts = posts;
        this.settings = settings;
        this.content = content;
        this.categories = categories;
        this.products = products;
        this.designs = designs;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> site() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("settings", settings.publicValues());
        out.put("settingsHi", settings.publicValuesHi());

        Map<String, List<Map<String, Object>>> sections = new LinkedHashMap<>();
        for (ContentItem c : content.findByActiveTrueOrderBySectionAscSortOrderAscIdAsc()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", c.getTitle());
            m.put("body", c.getBody());
            m.put("icon", c.getIcon());
            m.put("linkLabel", c.getLinkLabel());
            m.put("linkUrl", c.getLinkUrl());
            if (c.getTitleHi() != null) {
                m.put("titleHi", c.getTitleHi());
            }
            if (c.getBodyHi() != null) {
                m.put("bodyHi", c.getBodyHi());
            }
            sections.computeIfAbsent(c.getSection(), k -> new ArrayList<>()).add(m);
        }
        out.put("sections", sections);

        out.put("categories", categories.findByActiveTrueOrderBySortOrderAscIdAsc().stream()
                .map(c -> Map.of("name", c.getName(), "slug", c.getSlug())).toList());

        out.put("products", products.findByActiveTrueOrderBySortOrderAscIdAsc().stream().map(p -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", p.getName());
            m.put("slug", p.getSlug());
            m.put("description", p.getDescription());
            m.put("material", p.getMaterial());
            m.put("sizes", p.getSizes());
            m.put("packing", p.getPacking());
            m.put("imageUrl", p.getImageUrl());
            m.put("imageFit", p.isImageFit());
            m.put("gallery", List.copyOf(p.getGallery()));
            m.put("nameHi", p.getNameHi());
            m.put("descriptionHi", p.getDescriptionHi());
            m.put("hasPrice", p.getPriceInr() != null || p.getPriceUsd() != null);
            m.put("featured", p.isFeatured());
            m.put("categories", p.getCategories().stream().filter(c -> c.isActive()).map(c -> c.getName()).toList());
            return m;
        }).toList());

        Map<Long, Map<String, Object>> groups = new LinkedHashMap<>();
        for (Design d : designs.findPublic()) {
            Map<String, Object> g = groups.computeIfAbsent(d.getGroup().getId(), id -> {
                Map<String, Object> gm = new LinkedHashMap<>();
                gm.put("name", d.getGroup().getName());
                gm.put("slug", d.getGroup().getSlug());
                gm.put("designs", new ArrayList<Map<String, Object>>());
                return gm;
            });
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> list = (List<Map<String, Object>>) g.get("designs");
            Map<String, Object> dm = new LinkedHashMap<>();
            dm.put("code", d.getCode());
            dm.put("imageUrl", d.getImageUrl());
            dm.put("title", d.getTitle());
            dm.put("colours", d.getColours());
            list.add(dm);
        }
        out.put("designGroups", new ArrayList<>(groups.values()));
        out.put("posts", posts.publicList());
        return out;
    }
}
