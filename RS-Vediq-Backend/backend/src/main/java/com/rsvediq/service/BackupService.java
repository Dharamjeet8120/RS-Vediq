package com.rsvediq.service;

import com.rsvediq.entity.Category;
import com.rsvediq.entity.ContentItem;
import com.rsvediq.entity.Design;
import com.rsvediq.entity.DesignGroup;
import com.rsvediq.entity.Post;
import com.rsvediq.entity.Product;
import com.rsvediq.entity.SiteSetting;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.BuyerRepository;
import com.rsvediq.repository.CategoryRepository;
import com.rsvediq.repository.ContentItemRepository;
import com.rsvediq.repository.DesignGroupRepository;
import com.rsvediq.repository.DesignRepository;
import com.rsvediq.repository.EnquiryRepository;
import com.rsvediq.repository.PostRepository;
import com.rsvediq.repository.ProductRepository;
import com.rsvediq.repository.QuotationRepository;
import com.rsvediq.repository.SalesOrderRepository;
import com.rsvediq.repository.SiteSettingRepository;
import com.rsvediq.util.Texts;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * One-click backup of the whole website (texts, sections, filters, products,
 * designs, articles) as a JSON file, and restore from such a file.
 * Business records (buyers, enquiries, quotations, orders) are included in the
 * download for safe keeping but are never overwritten by a restore.
 * Photos stay in the image library; the backup keeps their links.
 */
@Service
public class BackupService {

    private static final int VERSION = 3;

    private final SiteSettingRepository settings;
    private final ContentItemRepository content;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final DesignGroupRepository groups;
    private final DesignRepository designs;
    private final PostRepository posts;
    private final BuyerRepository buyers;
    private final EnquiryRepository enquiries;
    private final QuotationRepository quotations;
    private final SalesOrderRepository orders;
    private final ActivityService activity;

    public BackupService(SiteSettingRepository settings, ContentItemRepository content, CategoryRepository categories,
                         ProductRepository products, DesignGroupRepository groups, DesignRepository designs,
                         PostRepository posts, BuyerRepository buyers, EnquiryRepository enquiries,
                         QuotationRepository quotations, SalesOrderRepository orders, ActivityService activity) {
        this.settings = settings;
        this.content = content;
        this.categories = categories;
        this.products = products;
        this.groups = groups;
        this.designs = designs;
        this.posts = posts;
        this.buyers = buyers;
        this.enquiries = enquiries;
        this.quotations = quotations;
        this.orders = orders;
        this.activity = activity;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> export(boolean includeBusiness) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("app", "rsvediq");
        b.put("version", VERSION);
        b.put("exportedAt", LocalDateTime.now().toString());
        b.put("settings", settings.findAll().stream().map(s -> map("key", s.getKey(), "value", s.getValue(), "valueHi", s.getValueHi())).toList());
        b.put("content", content.findAll().stream().map(c -> map("section", c.getSection(), "title", c.getTitle(), "body", c.getBody(),
                "titleHi", c.getTitleHi(), "bodyHi", c.getBodyHi(), "icon", c.getIcon(), "linkLabel", c.getLinkLabel(),
                "linkUrl", c.getLinkUrl(), "sortOrder", c.getSortOrder(), "active", c.isActive())).toList());
        b.put("categories", categories.findAll().stream().map(c -> map("name", c.getName(), "slug", c.getSlug(),
                "sortOrder", c.getSortOrder(), "active", c.isActive())).toList());
        b.put("products", products.findAll().stream().map(p -> {
            Map<String, Object> m = map("name", p.getName(), "slug", p.getSlug(), "description", p.getDescription(),
                    "material", p.getMaterial(), "sizes", p.getSizes(), "packing", p.getPacking(), "imageUrl", p.getImageUrl(),
                    "imageFit", p.isImageFit(), "featured", p.isFeatured(), "sortOrder", p.getSortOrder(), "active", p.isActive(),
                    "priceInr", p.getPriceInr(), "priceUsd", p.getPriceUsd(), "priceUnit", p.getPriceUnit(), "moq", p.getMoq(),
                    "nameHi", p.getNameHi(), "descriptionHi", p.getDescriptionHi());
            m.put("gallery", new ArrayList<>(p.getGallery()));
            m.put("categories", p.getCategories().stream().map(Category::getSlug).toList());
            return m;
        }).toList());
        b.put("designGroups", groups.findAll().stream().map(g -> map("name", g.getName(), "slug", g.getSlug(),
                "sortOrder", g.getSortOrder(), "active", g.isActive())).toList());
        b.put("designs", designs.findAll().stream().map(d -> map("code", d.getCode(), "group", d.getGroup().getSlug(),
                "imageUrl", d.getImageUrl(), "title", d.getTitle(), "colours", d.getColours(), "sortOrder", d.getSortOrder(),
                "active", d.isActive())).toList());
        b.put("posts", posts.findAll().stream().map(p -> map("title", p.getTitle(), "slug", p.getSlug(), "excerpt", p.getExcerpt(),
                "body", p.getBody(), "coverImage", p.getCoverImage(), "published", p.isPublished(),
                "publishedAt", p.getPublishedAt() == null ? null : p.getPublishedAt().toString())).toList());
        if (includeBusiness) {
            b.put("buyers", buyers.findAll());
            b.put("enquiries", enquiries.findAll());
            b.put("quotations", quotations.findAll());
            b.put("orders", orders.findAll());
        }
        activity.record("BACKUP", "Website", null, includeBusiness ? "Full backup downloaded" : "Website backup downloaded");
        return b;
    }

    /** Replaces website content with the backup. Runs in one transaction: all or nothing. */
    @Transactional
    @SuppressWarnings("unchecked")
    public Map<String, Object> restore(Map<String, Object> b) {
        if (b == null || !"rsvediq".equals(b.get("app")) || !(b.get("version") instanceof Number)) {
            throw ApiException.badRequest("This is not an RS Vediq backup file");
        }
        Map<String, Integer> counts = new LinkedHashMap<>();

        int s = 0;
        for (Map<String, Object> m : list(b, "settings")) {
            String key = str(m, "key");
            SiteSetting row = key == null ? null : settings.findById(key).orElse(null);
            if (row != null && !"System".equals(row.getGroupName())) {
                row.setValue(str(m, "value"));
                row.setValueHi(str(m, "valueHi"));
                s++;
            }
        }
        counts.put("settings", s);

        if (b.containsKey("content")) {
            content.deleteAll(content.findAll());
            content.flush();
            for (Map<String, Object> m : list(b, "content")) {
                ContentItem c = new ContentItem();
                c.setSection(Texts.clip(str(m, "section"), 40));
                c.setTitle(Texts.orDefault(Texts.clip(str(m, "title"), 200), "-"));
                c.setBody(Texts.clip(str(m, "body"), 2000));
                c.setTitleHi(Texts.clip(str(m, "titleHi"), 300));
                c.setBodyHi(Texts.clip(str(m, "bodyHi"), 3000));
                c.setIcon(Texts.clip(str(m, "icon"), 40));
                c.setLinkLabel(Texts.clip(str(m, "linkLabel"), 80));
                c.setLinkUrl(Texts.clip(str(m, "linkUrl"), 300));
                c.setSortOrder(num(m, "sortOrder"));
                c.setActive(bool(m, "active", true));
                content.save(c);
            }
            counts.put("content", list(b, "content").size());
        }

        if (b.containsKey("products")) {
            products.deleteAll(products.findAll());
            products.flush();
            categories.deleteAll(categories.findAll());
            categories.flush();
            Map<String, Category> bySlug = new HashMap<>();
            for (Map<String, Object> m : list(b, "categories")) {
                Category c = new Category();
                c.setName(Texts.orDefault(str(m, "name"), "Filter"));
                c.setSlug(Texts.orDefault(str(m, "slug"), Texts.slugify(c.getName())));
                c.setSortOrder(num(m, "sortOrder"));
                c.setActive(bool(m, "active", true));
                categories.save(c);
                bySlug.put(c.getSlug(), c);
            }
            for (Map<String, Object> m : list(b, "products")) {
                Product p = new Product();
                p.setName(Texts.orDefault(str(m, "name"), "Product"));
                p.setSlug(Texts.orDefault(str(m, "slug"), Texts.slugify(p.getName())));
                p.setDescription(str(m, "description"));
                p.setMaterial(str(m, "material"));
                p.setSizes(str(m, "sizes"));
                p.setPacking(str(m, "packing"));
                p.setImageUrl(str(m, "imageUrl"));
                p.setImageFit(bool(m, "imageFit", false));
                p.setFeatured(bool(m, "featured", false));
                p.setSortOrder(num(m, "sortOrder"));
                p.setActive(bool(m, "active", true));
                p.setPriceInr(dec(m, "priceInr"));
                p.setPriceUsd(dec(m, "priceUsd"));
                p.setPriceUnit(str(m, "priceUnit"));
                p.setMoq(str(m, "moq"));
                p.setNameHi(str(m, "nameHi"));
                p.setDescriptionHi(str(m, "descriptionHi"));
                if (m.get("gallery") instanceof List<?> g) {
                    g.stream().filter(x -> x instanceof String).map(x -> (String) x).limit(12).forEach(p.getGallery()::add);
                }
                LinkedHashSet<Category> cats = new LinkedHashSet<>();
                if (m.get("categories") instanceof List<?> cl) {
                    cl.forEach(x -> {
                        Category c = bySlug.get(String.valueOf(x));
                        if (c != null) {
                            cats.add(c);
                        }
                    });
                }
                p.setCategories(cats);
                products.save(p);
            }
            counts.put("products", list(b, "products").size());
        }

        if (b.containsKey("designs")) {
            designs.deleteAll(designs.findAll());
            designs.flush();
            groups.deleteAll(groups.findAll());
            groups.flush();
            Map<String, DesignGroup> bySlug = new HashMap<>();
            for (Map<String, Object> m : list(b, "designGroups")) {
                DesignGroup g = new DesignGroup();
                g.setName(Texts.orDefault(str(m, "name"), "Group"));
                g.setSlug(Texts.orDefault(str(m, "slug"), Texts.slugify(g.getName())));
                g.setSortOrder(num(m, "sortOrder"));
                g.setActive(bool(m, "active", true));
                groups.save(g);
                bySlug.put(g.getSlug(), g);
            }
            int d = 0;
            for (Map<String, Object> m : list(b, "designs")) {
                DesignGroup g = bySlug.get(str(m, "group"));
                if (g == null || str(m, "code") == null || str(m, "imageUrl") == null) {
                    continue;
                }
                Design x = new Design();
                x.setCode(str(m, "code"));
                x.setGroup(g);
                x.setImageUrl(str(m, "imageUrl"));
                x.setTitle(str(m, "title"));
                x.setColours(str(m, "colours"));
                x.setSortOrder(num(m, "sortOrder"));
                x.setActive(bool(m, "active", true));
                designs.save(x);
                d++;
            }
            counts.put("designs", d);
        }

        if (b.containsKey("posts")) {
            posts.deleteAll(posts.findAll());
            posts.flush();
            for (Map<String, Object> m : list(b, "posts")) {
                Post p = new Post();
                p.setTitle(Texts.orDefault(str(m, "title"), "Article"));
                p.setSlug(Texts.orDefault(str(m, "slug"), Texts.slugify(p.getTitle())));
                p.setExcerpt(str(m, "excerpt"));
                p.setBody(str(m, "body"));
                p.setCoverImage(str(m, "coverImage"));
                p.setPublished(bool(m, "published", false));
                String at = str(m, "publishedAt");
                p.setPublishedAt(at == null ? null : LocalDateTime.parse(at));
                posts.save(p);
            }
            counts.put("posts", list(b, "posts").size());
        }
        activity.record("RESTORE", "Website", null, "Restored from backup: " + counts);
        return Map.of("restored", counts);
    }

    // ------------------------------------------------------------------ helpers

    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> list(Map<String, Object> b, String key) {
        Object v = b.get(key);
        if (!(v instanceof List<?> l)) {
            return List.of();
        }
        return l.stream().filter(x -> x instanceof Map).map(x -> (Map<String, Object>) x).toList();
    }

    private static String str(Map<String, Object> m, String k) {
        Object v = m.get(k);
        return v == null ? null : String.valueOf(v);
    }

    private static int num(Map<String, Object> m, String k) {
        return m.get(k) instanceof Number n ? n.intValue() : 0;
    }

    private static boolean bool(Map<String, Object> m, String k, boolean def) {
        return m.get(k) instanceof Boolean x ? x : def;
    }

    private static BigDecimal dec(Map<String, Object> m, String k) {
        Object v = m.get(k);
        if (v == null) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(v));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
