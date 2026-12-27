package com.rsvediq.entity;

import java.util.List;

/**
 * The repeating blocks of the website that admins can edit item by item.
 * Each definition tells the admin panel which fields that block uses.
 */
public record ContentSection(
        String key,
        String page,
        String label,
        String titleLabel,
        String bodyLabel,
        boolean usesIcon,
        boolean usesLink) {

    public static final List<String> ICONS = List.of(
            "home", "globe", "store", "truck", "laptop", "school", "gift", "ship",
            "shield", "chart", "tag", "chat", "star", "box", "leaf", "clock");

    public static final List<ContentSection> ALL = List.of(
            new ContentSection("HOME_STATS", "Home", "Stats bar (below hero)", "Big text (e.g. 58+)", "Small label", false, false),
            new ContentSection("HOME_BUY_WAYS", "Home", "Two ways to buy (cards)", "Card title", "Card text", true, true),
            new ContentSection("HOME_WHO", "Home", "Who we supply (icon tiles)", "Buyer type", null, true, false),
            new ContentSection("HOME_WHY", "Home", "Why buyers work with us", "Title", "Text", true, false),
            new ContentSection("HOME_STEPS", "Home", "How an order works (steps)", "Step title", "Step text", false, false),
            new ContentSection("HOME_TESTIMONIALS", "Home", "Buyer testimonials (only real ones)", "Buyer name, company & city", "What they said", false, false),
            new ContentSection("WHOLESALE_WHO", "Wholesale", "Who we supply (list)", "List item", null, false, false),
            new ContentSection("WHOLESALE_GET", "Wholesale", "What you get (list)", "List item", null, false, false),
            new ContentSection("WHOLESALE_TERMS", "Wholesale", "Typical wholesale terms (table)", "Item", "Details", false, false),
            new ContentSection("EXPORT_SERVICES", "Export", "Export services (list)", "List item", null, false, false),
            new ContentSection("EXPORT_PRICE_TERMS", "Export", "Price terms (table)", "Term (e.g. FOB)", "Meaning", false, false),
            new ContentSection("EXPORT_DOCS", "Export", "Shipping documents (list)", "List item", null, false, false),
            new ContentSection("EXPORT_REGISTRATIONS", "Export", "Registrations (list)", "List item", null, false, false),
            new ContentSection("EXPORT_MARKETS", "Export", "Markets we welcome (tags)", "Market / country", null, false, false),
            new ContentSection("OEM_CUSTOMISE", "OEM", "What we can customise (cards)", "Title", "Text", false, false),
            new ContentSection("OEM_STEPS", "OEM", "From idea to shelf (steps)", "Step title", "Step text", false, false),
            new ContentSection("ABOUT_VALUES", "About", "What we stand for (list)", "Value (bold)", "Explanation", false, false),
            new ContentSection("CONTACT_FAQ", "Contact", "FAQ (questions & answers)", "Question", "Answer", false, false)
    );

    public static boolean exists(String key) {
        return ALL.stream().anyMatch(s -> s.key().equals(key));
    }
}
