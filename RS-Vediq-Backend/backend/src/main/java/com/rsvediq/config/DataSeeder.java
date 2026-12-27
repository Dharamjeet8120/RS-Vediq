package com.rsvediq.config;

import com.rsvediq.entity.AdminRole;
import com.rsvediq.entity.AdminUser;
import com.rsvediq.entity.Category;
import com.rsvediq.entity.ContentItem;
import com.rsvediq.entity.Design;
import com.rsvediq.entity.DesignGroup;
import com.rsvediq.entity.Media;
import com.rsvediq.entity.Product;
import com.rsvediq.entity.SiteSetting;
import com.rsvediq.repository.AdminUserRepository;
import com.rsvediq.repository.CategoryRepository;
import com.rsvediq.repository.ContentItemRepository;
import com.rsvediq.repository.DesignGroupRepository;
import com.rsvediq.repository.DesignRepository;
import com.rsvediq.repository.MediaRepository;
import com.rsvediq.repository.ProductRepository;
import com.rsvediq.repository.SiteSettingRepository;
import com.rsvediq.service.MediaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Fills an empty database with everything from the original website on the
 * first start: admin login, all texts, page blocks, filters, 11 products,
 * 58 designs and their photos. Later starts only add new settings keys and
 * never touch what admins have changed.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AdminUserRepository admins;
    private final SiteSettingRepository settings;
    private final ContentItemRepository content;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final DesignGroupRepository groups;
    private final DesignRepository designs;
    private final MediaRepository mediaRepo;
    private final MediaService media;
    private final com.rsvediq.repository.PostRepository posts;
    private final PasswordEncoder encoder;
    private final TransactionTemplate tx;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminName;

    public DataSeeder(AdminUserRepository admins, SiteSettingRepository settings, ContentItemRepository content,
                      CategoryRepository categories, ProductRepository products, DesignGroupRepository groups,
                      DesignRepository designs, MediaRepository mediaRepo, MediaService media,
                      com.rsvediq.repository.PostRepository posts, PasswordEncoder encoder, TransactionTemplate tx,
                      @Value("${app.admin.email}") String adminEmail,
                      @Value("${app.admin.password}") String adminPassword,
                      @Value("${app.admin.name}") String adminName) {
        this.admins = admins;
        this.settings = settings;
        this.content = content;
        this.categories = categories;
        this.products = products;
        this.groups = groups;
        this.designs = designs;
        this.mediaRepo = mediaRepo;
        this.media = media;
        this.posts = posts;
        this.encoder = encoder;
        this.tx = tx;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminName = adminName;
    }

    @Override
    public void run(ApplicationArguments args) {
        tx.executeWithoutResult(s -> seedAdmin());
        Map<String, String> images = seedImages(); // one transaction per image
        tx.executeWithoutResult(s -> seedSettings(images));
        tx.executeWithoutResult(s -> seedContent());
        tx.executeWithoutResult(s -> seedCatalogue(images));
        tx.executeWithoutResult(s -> seedPosts());
    }

    // ------------------------------------------------------------------ admin

    private void seedAdmin() {
        if (admins.count() > 0) {
            return;
        }
        AdminUser u = new AdminUser();
        u.setName(adminName);
        u.setEmail(adminEmail.strip().toLowerCase());
        u.setPasswordHash(encoder.encode(adminPassword));
        u.setRole(AdminRole.SUPER_ADMIN);
        admins.save(u);
        log.info("Created first admin login: {} (change the password after logging in)", u.getEmail());
        if ("Admin@12345".equals(adminPassword)) {
            log.warn("Default admin password is in use. Set ADMIN_PASSWORD or change it in the admin panel.");
        }
    }

    // ------------------------------------------------------------------ images

    /** Original website photos, imported into the image library once. */
    static final List<String> SEED_IMAGES = buildImageList();

    private static List<String> buildImageList() {
        List<String> names = new java.util.ArrayList<>(List.of(
                "logo.png", "plain-socks.jpg", "oem-socks.jpg", "school-socks.jpg", "kids-socks.jpg", "bamboo-socks.jpg"));
        IntStream.rangeClosed(1, 59).filter(i -> i != 18).forEach(i -> names.add(String.format("s%02d.jpg", i)));
        return names;
    }

    /** Returns original file name -> /media/... URL (empty when images were imported before). */
    private Map<String, String> seedImages() {
        Map<String, String> map = new HashMap<>();
        if (mediaRepo.count() > 0) {
            return map;
        }
        for (String name : SEED_IMAGES) {
            ClassPathResource res = new ClassPathResource("static/img/" + name);
            if (!res.exists()) {
                continue;
            }
            try (InputStream in = res.getInputStream()) {
                Media m = media.store(in.readAllBytes(), name, null);
                map.put(name, m.getUrl());
            } catch (IOException | RuntimeException e) {
                log.warn("Could not import {}: {}", name, e.getMessage());
            }
        }
        log.info("Imported {} website images into the image library", map.size());
        return map;
    }

    private static String img(Map<String, String> images, String name) {
        return images.getOrDefault(name, "/img/" + name);
    }

    // ------------------------------------------------------------------ settings

    private void seedSettings(Map<String, String> images) {
        int sort = 0;
        int added = 0;
        for (SettingDefaults.Def d : SettingDefaults.ALL) {
            sort++;
            SiteSetting s = settings.findById(d.key()).orElse(null);
            if (s == null) {
                s = new SiteSetting();
                s.setKey(d.key());
                s.setValue(withImages(d.value(), images));
                added++;
            }
            // Hindi text only while the English text is still the original (never overwrite admin work)
            String hi = HindiDefaults.TEXTS.get(d.key());
            if (hi != null && (s.getValueHi() == null || s.getValueHi().isBlank())
                    && d.value().equals(s.getValue())) {
                s.setValueHi(hi);
            }
            // labels/help/order follow the code; the value stays as the admin set it
            s.setGroupName(d.group());
            s.setLabel(d.label());
            s.setInputType(d.type());
            s.setHelp(d.help());
            s.setSortOrder(sort);
            s.setPublicVisible(d.isPublic());
            settings.save(s);
        }
        if (added > 0) {
            log.info("Added {} website settings", added);
        }
    }

    /** "/img/logo.png" -> "/media/1/logo.png" when that photo was just imported. */
    private static String withImages(String value, Map<String, String> images) {
        if (value == null || images.isEmpty() || !value.contains("/img/")) {
            return value;
        }
        return value.lines().map(line -> {
            String t = line.strip();
            return t.startsWith("/img/") ? img(images, t.substring(5)) : line;
        }).collect(Collectors.joining("\n"));
    }

    // ------------------------------------------------------------------ content blocks

    private static final String SEEDED_KEY = "system.seeded_sections";

    /**
     * Fills each page block once. Blocks added in later versions (e.g. FAQ) are
     * filled on existing websites too; blocks an admin emptied stay empty.
     */
    private void seedContent() {
        SiteSetting marker = settings.findById(SEEDED_KEY).orElseGet(() -> {
            SiteSetting m = new SiteSetting();
            m.setKey(SEEDED_KEY);
            m.setValue("");
            m.setGroupName(SettingDefaults.SYSTEM_GROUP);
            m.setLabel("Seeded page sections");
            m.setInputType("TEXT");
            m.setPublicVisible(false);
            return m;
        });
        java.util.Set<String> done = new java.util.LinkedHashSet<>(
                java.util.Arrays.stream((marker.getValue() == null ? "" : marker.getValue()).split(","))
                        .map(String::strip).filter(x -> !x.isEmpty()).toList());
        Map<String, List<ContentDefaults.Item>> bySection = ContentDefaults.ALL.stream()
                .collect(Collectors.groupingBy(ContentDefaults.Item::section, java.util.LinkedHashMap::new, Collectors.toList()));
        int added = 0;
        for (Map.Entry<String, List<ContentDefaults.Item>> e : bySection.entrySet()) {
            if (done.contains(e.getKey())) {
                continue;
            }
            if (content.countBySection(e.getKey()) == 0) {
                int order = 0;
                for (ContentDefaults.Item i : e.getValue()) {
                    ContentItem c = new ContentItem();
                    c.setSection(i.section());
                    c.setTitle(i.title());
                    c.setBody(i.body());
                    c.setIcon(i.icon());
                    c.setLinkLabel(i.linkLabel());
                    c.setLinkUrl(i.linkUrl());
                    c.setSortOrder(++order);
                    content.save(c);
                    added++;
                }
            }
            done.add(e.getKey());
        }
        marker.setValue(String.join(",", done));
        marker.setSortOrder(0);
        settings.save(marker);
        if (added > 0) {
            log.info("Added {} page content items", added);
        }
    }

    // ------------------------------------------------------------------ products & designs

    private record P(String name, String image, boolean fit, boolean featured, List<String> cats, String desc,
                     String material, String sizes, String packing) {
    }

    private static final List<P> PRODUCTS = List.of(
            new P("Formal & plain crew", "s04.jpg", false, true, List.of("Men"),
                    "Smooth, fine-knit crew socks for office, school and formal wear.",
                    "Combed cotton / nylon / spandex", "Free size, UK 6–11", "Pair, 3-pair, 12-pair box"),
            new P("Patterned crew socks", "s06.jpg", false, true, List.of("Men"),
                    "Stripes, dots and textured designs in mid-calf length.",
                    "Cotton / nylon / spandex", "Free size, UK 6–11", "Pair, 3-pair, 12-pair box"),
            new P("Ankle socks", "s24.jpg", false, true, List.of("Men", "Women"),
                    "Everyday quarter-length socks in argyle, printed and plain designs.",
                    "Combed cotton / spandex", "Free size, UK 6–11", "3 or 5-pair packs"),
            new P("Low-cut sneaker socks", "s37.jpg", false, false, List.of("Men", "Women", "Sports"),
                    "Sits just below the shoe line — bold stripes or classic solids.",
                    "Cotton / polyester / spandex", "Free size", "3 or 5-pair packs"),
            new P("Women's fashion socks", "s45.jpg", false, false, List.of("Women"),
                    "Colourful prints, motifs and contrast heels for everyday style.",
                    "Cotton / spandex", "Free size, UK 3–7", "3 or 5-pair packs"),
            new P("Sports cushioned socks", "s47.jpg", false, true, List.of("Women", "Men", "Sports"),
                    "Cushioned sole and arch support with breathable mesh zones.",
                    "Cotton / polyester / spandex", "S, M, L", "3-pair bundle"),
            new P("Women's low-cut socks", "s54.jpg", false, false, List.of("Women"),
                    "Light, soft low-cut socks in prints, stripes and pastels.",
                    "Cotton / spandex", "Free size, UK 3–7", "5-pair pack"),
            new P("School socks", "school-socks.jpg", true, true, List.of("Kids", "School"),
                    "Durable school socks in white, navy, grey and black, with stripes in school colours on request.",
                    "Cotton / nylon / spandex", "Age 3–16", "Pairs or school bulk packs"),
            new P("Kids socks", "kids-socks.jpg", true, true, List.of("Kids"),
                    "Soft, colourful socks for babies and children, in fun prints and stripes.",
                    "Soft cotton / spandex", "Age 0–12", "3 or 5-pair packs"),
            new P("Bamboo socks", "bamboo-socks.jpg", true, false, List.of("Men", "Women"),
                    "Soft, breathable and moisture-wicking socks made with bamboo fibre — popular with export buyers.",
                    "Bamboo viscose / cotton / spandex", "Free size, UK 4–11", "3 or 5-pair packs"),
            new P("No-show / loafer socks", "s59.jpg", false, false, List.of("Men", "Women"),
                    "Hidden fit with heel grip for loafers, flats and sneakers.",
                    "Cotton or nylon blend", "Free size", "5-pair pack")
    );

    private void seedCatalogue(Map<String, String> images) {
        if (categories.count() == 0) {
            List<String> names = List.of("Men", "Women", "Kids", "School", "Sports");
            for (int i = 0; i < names.size(); i++) {
                Category c = new Category();
                c.setName(names.get(i));
                c.setSlug(names.get(i).toLowerCase());
                c.setSortOrder(i + 1);
                categories.save(c);
            }
        }
        if (products.count() == 0) {
            Map<String, Category> byName = categories.findAll().stream()
                    .collect(Collectors.toMap(Category::getName, c -> c, (a, b) -> a));
            int sort = 0;
            for (P p : PRODUCTS) {
                Product e = new Product();
                e.setName(p.name());
                e.setSlug(com.rsvediq.util.Texts.slugify(p.name()));
                e.setDescription(p.desc());
                e.setMaterial(p.material());
                e.setSizes(p.sizes());
                e.setPacking(p.packing());
                e.setImageUrl(img(images, p.image()));
                e.setImageFit(p.fit());
                e.setFeatured(p.featured());
                e.setSortOrder(++sort);
                e.setCategories(p.cats().stream().map(byName::get).filter(java.util.Objects::nonNull)
                        .collect(Collectors.toCollection(LinkedHashSet::new)));
                products.save(e);
            }
            log.info("Added {} products", PRODUCTS.size());
        }
        if (groups.count() == 0 && designs.count() == 0) {
            record G(String name, List<Integer> numbers) {
            }
            List<G> list = List.of(
                    new G("Crew & formal", range(1, 16)),
                    new G("Ankle", range(17, 29).stream().filter(n -> n != 18).toList()),
                    new G("Low-cut & no-show", concat(range(30, 40), List.of(59))),
                    new G("Women's ankle", range(41, 50)),
                    new G("Women's low-cut", range(51, 58)));
            int code = 101;
            int gSort = 0;
            int dSort = 0;
            for (G g : list) {
                DesignGroup dg = new DesignGroup();
                dg.setName(g.name());
                dg.setSlug(com.rsvediq.util.Texts.slugify(g.name()));
                dg.setSortOrder(++gSort);
                groups.save(dg);
                for (int n : g.numbers()) {
                    Design d = new Design();
                    d.setCode("RSV-" + code++);
                    d.setGroup(dg);
                    d.setImageUrl(img(images, String.format("s%02d.jpg", n)));
                    d.setSortOrder(++dSort);
                    designs.save(d);
                }
            }
            log.info("Added {} designs in {} groups", code - 101, list.size());
        }
    }

    /** One first article so the News page is not empty (based only on the website's own content). */
    private void seedPosts() {
        if (posts.count() > 0) {
            return;
        }
        com.rsvediq.entity.Post p = new com.rsvediq.entity.Post();
        p.setTitle("Welcome to our new website");
        p.setSlug("welcome-to-our-new-website");
        p.setExcerpt("Browse our sock range and design catalogue, add designs to your enquiry list and request a quote or samples online.");
        p.setBody("""
                Our new website makes it easier to work with RS Vediq International.

                ## What you can do here
                - Browse the **product range** and the numbered **design catalogue**
                - Add designs to your **enquiry list** and request a quotation or samples in one go
                - Register as a buyer to see **wholesale prices** after approval
                - Follow your **quotations and orders** online

                ## Domestic wholesale and export
                We supply retailers, distributors, uniform suppliers and online sellers across India, and importers,
                brands and chain stores abroad — in ready designs or made to order under your own label.

                Have a question? Use the quote form or message us on WhatsApp.
                """.strip());
        p.setCoverImage(settings.findById("home.hero_images").map(x -> x.getValue() == null ? null : x.getValue().split("\n")[0]).orElse(null));
        p.setPublished(true);
        p.setPublishedAt(java.time.LocalDateTime.now());
        posts.save(p);
    }

    private static List<Integer> range(int a, int b) {
        return IntStream.rangeClosed(a, b).boxed().toList();
    }

    private static List<Integer> concat(List<Integer> a, List<Integer> b) {
        List<Integer> out = new java.util.ArrayList<>(a);
        out.addAll(b);
        return out;
    }
}
