package com.rsvediq.controller;

import com.rsvediq.service.SettingService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;

/**
 * Serves the website with search-engine and share-preview tags filled in from
 * the admin settings (title, description, Open Graph image, company details),
 * plus robots.txt and sitemap.xml.
 */
@Controller
public class SeoController {

    private final SettingService settings;
    private final com.rsvediq.repository.ProductRepository products;
    private final com.rsvediq.repository.PostRepository posts;
    private volatile String template;

    public SeoController(SettingService settings, com.rsvediq.repository.ProductRepository products,
                         com.rsvediq.repository.PostRepository posts) {
        this.settings = settings;
        this.products = products;
        this.posts = posts;
    }

    /** Website pages (React app). Each address returns the same page; the app shows the right section. */
    @GetMapping(value = {"/", "/index.html", "/products", "/wholesale", "/export", "/oem", "/about", "/contact", "/blog", "/account"})
    public ResponseEntity<String> index(HttpServletRequest req) throws IOException {
        Map<String, String> s = settings.publicValues();
        return render(req, s, val(s, "seo.title", "RS Vediq International"), val(s, "seo.description", ""),
                val(s, "seo.og_image", val(s, "company.logo", "/img/logo.png")), "/", "website");
    }

    /** Own link for every product: /products/bamboo-socks (opens the product on the website). */
    @GetMapping("/products/{slug}")
    public ResponseEntity<String> product(@org.springframework.web.bind.annotation.PathVariable String slug, HttpServletRequest req) throws IOException {
        Map<String, String> s = settings.publicValues();
        var p = products.findByActiveTrueOrderBySortOrderAscIdAsc().stream().filter(x -> x.getSlug().equals(slug)).findFirst().orElse(null);
        if (p == null) {
            return index(req);
        }
        String company = val(s, "company.name", "RS Vediq International");
        String desc = (p.getDescription() == null ? "" : p.getDescription() + " ")
                + (p.getMaterial() == null ? "" : "Material: " + p.getMaterial() + ". ") + "Wholesale & export from " + company + ".";
        return render(req, s, p.getName() + " – " + company, desc.strip(),
                p.getImageUrl() == null ? val(s, "seo.og_image", "/img/logo.png") : p.getImageUrl(), "/products/" + p.getSlug(), "product");
    }

    /** Own link for every news article: /blog/my-article */
    @GetMapping("/blog/{slug}")
    public ResponseEntity<String> article(@org.springframework.web.bind.annotation.PathVariable String slug, HttpServletRequest req) throws IOException {
        Map<String, String> s = settings.publicValues();
        var p = posts.findBySlugAndPublishedTrue(slug).orElse(null);
        if (p == null) {
            return index(req);
        }
        return render(req, s, p.getTitle() + " – " + val(s, "company.name", "RS Vediq International"),
                p.getExcerpt() == null ? val(s, "seo.description", "") : p.getExcerpt(),
                p.getCoverImage() == null || p.getCoverImage().isBlank() ? val(s, "seo.og_image", "/img/logo.png") : p.getCoverImage(),
                "/blog/" + p.getSlug(), "article");
    }

    private ResponseEntity<String> render(HttpServletRequest req, Map<String, String> s, String title, String desc,
                                          String imageUrl, String path, String type) throws IOException {
        String base = baseUrl(req);
        String image = absolute(base, imageUrl);

        String html = template();
        html = html.replaceFirst("<title>[^<]*</title>", Matcher.quoteReplacement("<title>" + attr(title) + "</title>"));
        html = html.replaceFirst("<meta name=\"description\" content=\"[^\"]*\">",
                Matcher.quoteReplacement("<meta name=\"description\" content=\"" + attr(desc) + "\">"));

        StringBuilder head = new StringBuilder();
        head.append("<link rel=\"canonical\" href=\"").append(attr(base + path)).append("\">\n");
        meta(head, "property", "og:type", type);
        meta(head, "property", "og:site_name", val(s, "company.name", "RS Vediq International"));
        meta(head, "property", "og:title", title);
        meta(head, "property", "og:description", desc);
        meta(head, "property", "og:url", base + path);
        meta(head, "property", "og:image", image);
        meta(head, "name", "twitter:card", "summary_large_image");
        head.append("<script type=\"application/ld+json\">").append(jsonLd(s, base)).append("</script>\n");
        html = html.replace("</head>", head + "</head>");

        return ResponseEntity.ok()
                .contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noCache())
                .body(html);
    }

    @GetMapping(value = "/robots.txt")
    public ResponseEntity<String> robots(HttpServletRequest req) {
        String body = "User-agent: *\nAllow: /\nDisallow: /admin\nDisallow: /api/\n\nSitemap: " + baseUrl(req) + "/sitemap.xml\n";
        return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(body);
    }

    @GetMapping(value = "/sitemap.xml")
    public ResponseEntity<String> sitemap(HttpServletRequest req) {
        String base = baseUrl(req);
        StringBuilder b = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n"
                + "  <url><loc>" + attr(base + "/") + "</loc><lastmod>" + LocalDate.now()
                + "</lastmod><changefreq>weekly</changefreq><priority>1.0</priority></url>\n");
        products.findByActiveTrueOrderBySortOrderAscIdAsc().forEach(p -> b.append("  <url><loc>").append(attr(base + "/products/" + p.getSlug()))
                .append("</loc><lastmod>").append(p.getUpdatedAt() == null ? LocalDate.now() : p.getUpdatedAt().toLocalDate())
                .append("</lastmod><priority>0.8</priority></url>\n"));
        posts.findTop30ByPublishedTrueOrderByPublishedAtDesc().forEach(p -> b.append("  <url><loc>").append(attr(base + "/blog/" + p.getSlug()))
                .append("</loc><lastmod>").append(p.getUpdatedAt() == null ? LocalDate.now() : p.getUpdatedAt().toLocalDate())
                .append("</lastmod><priority>0.6</priority></url>\n"));
        String body = b.append("</urlset>\n").toString();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_XML).body(body);
    }

    // ------------------------------------------------------------------ helpers

    private String template() throws IOException {
        String t = template;
        if (t == null) {
            try (InputStream in = new ClassPathResource("static/index.html").getInputStream()) {
                t = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            template = t;
        }
        return t;
    }

    /** schema.org Organization: helps Google show the company name, logo and contact. */
    private static String jsonLd(Map<String, String> s, String base) {
        List<String> phones = new ArrayList<>();
        for (String p : val(s, "contact.phones", "").split("\n")) {
            if (!p.isBlank()) {
                phones.add(json(p.strip()));
            }
        }
        List<String> same = new ArrayList<>();
        for (String k : List.of("social.instagram", "social.facebook", "social.linkedin", "social.youtube")) {
            String v = val(s, k, "");
            if (v.startsWith("https://")) {
                same.add(json(v));
            }
        }
        StringBuilder b = new StringBuilder("{\"@context\":\"https://schema.org\",\"@type\":\"Organization\"");
        b.append(",\"name\":").append(json(val(s, "company.name", "RS Vediq International")));
        b.append(",\"url\":").append(json(base + "/"));
        b.append(",\"logo\":").append(json(absolute(base, val(s, "company.logo", "/img/logo.png"))));
        String email = val(s, "contact.email", "");
        if (!email.isEmpty()) {
            b.append(",\"email\":").append(json(email));
        }
        if (!phones.isEmpty()) {
            b.append(",\"telephone\":").append(phones.get(0));
        }
        String address = val(s, "contact.address", "");
        if (!address.isEmpty()) {
            b.append(",\"address\":").append(json(address.replace("\n", ", ")));
        }
        if (!same.isEmpty()) {
            b.append(",\"sameAs\":[").append(String.join(",", same)).append(']');
        }
        return b.append('}').toString();
    }

    private static void meta(StringBuilder b, String attrName, String key, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        b.append("<meta ").append(attrName).append("=\"").append(key).append("\" content=\"").append(attr(value)).append("\">\n");
    }

    private static String val(Map<String, String> s, String key, String fallback) {
        String v = s.get(key);
        return v == null || v.isBlank() ? fallback : v.strip();
    }

    private static String absolute(String base, String url) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        return base + (url.startsWith("/") ? url : "/" + url);
    }

    private static String baseUrl(HttpServletRequest req) {
        String scheme = req.getScheme();
        int port = req.getServerPort();
        boolean defaultPort = ("http".equals(scheme) && port == 80) || ("https".equals(scheme) && port == 443);
        return scheme + "://" + req.getServerName() + (defaultPort ? "" : ":" + port);
    }

    static String attr(String v) {
        return v.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;");
    }

    static String json(String v) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : v.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                case '<' -> b.append("\\u003c");
                case '>' -> b.append("\\u003e");
                case '&' -> b.append("\\u0026");
                default -> {
                    if (c < 0x20) {
                        b.append(String.format("\\u%04x", (int) c));
                    } else {
                        b.append(c);
                    }
                }
            }
        }
        return b.append('"').toString();
    }
}
