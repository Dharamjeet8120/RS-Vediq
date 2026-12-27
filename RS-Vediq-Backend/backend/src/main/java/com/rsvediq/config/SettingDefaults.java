package com.rsvediq.config;

import java.util.ArrayList;
import java.util.List;

/**
 * Every editable website text / setting with its first-time value (taken from
 * the original website). New entries added here appear in the admin panel on
 * the next start; existing values typed by admins are never overwritten.
 */
public final class SettingDefaults {

    private SettingDefaults() {
    }

    public record Def(String key, String group, String label, String type, String value, String help, boolean isPublic) {
    }

    /** Order of the tabs in Admin -> Website texts. */
    public static final List<String> GROUPS = List.of(
            "General", "Home", "Products", "Wholesale", "Export", "OEM", "About", "Contact", "SEO", "Notifications", "Documents", "Language");

    /** Internal bookkeeping, never shown in the admin panel or on the website. */
    public static final String SYSTEM_GROUP = "System";

    public static final List<Def> ALL = build();

    private static List<Def> build() {
        List<Def> d = new ArrayList<>();

        // ---------------- General ----------------
        d.add(t("company.name", "General", "Company name", "RS Vediq International"));
        d.add(t("company.tagline", "General", "Tagline under the logo", "Socks · Domestic & Export"));
        d.add(img("company.logo", "General", "Logo", "/img/logo.png"));
        d.add(t("topbar.text", "General", "Top bar text (left)", "Domestic wholesale · Export · OEM"));
        d.add(t("contact.email", "General", "Email shown on website", "rsvediq2020@gmail.com"));
        d.add(lines("contact.phones", "General", "Phone numbers (one per line)",
                "+91 81300 14332\n+91 93551 19025\n+91 79053 32699"));
        d.add(new Def("contact.whatsapp", "General", "WhatsApp number (with country code, digits only)", "TEXT",
                "918130014332", "Example: 918130014332 (91 = India). Used for all WhatsApp buttons.", true));
        d.add(t("contact.hours", "General", "Working days / hours", "Phone & WhatsApp · Monday to Saturday"));
        d.add(area("contact.address", "General", "Office address (optional)", ""));
        d.add(area("footer.about", "General", "Footer: short company line",
                "Socks for domestic wholesale and export. OEM and private label welcome."));
        d.add(t("footer.registrations", "General", "Footer: registrations line", "IEC · GST registered"));
        d.add(new Def("announcement.enabled", "General", "Show announcement bar at the top", "BOOLEAN", "false",
                "A thin coloured strip above the menu, e.g. for a trade fair or new collection.", true));
        d.add(t("announcement.text", "General", "Announcement text", "New winter collection — ask for the catalogue"));
        d.add(new Def("announcement.link", "General", "Announcement link", "TEXT", "#contact",
                "A page like #products, or a full https:// link. Leave empty for no link.", true));
        d.add(new Def("catalogue.file", "General", "Catalogue / price list (PDF)", "FILE", "",
                "Upload a PDF in the Image library and choose it here. A download button appears on the website.", true));
        d.add(t("catalogue.label", "General", "Catalogue button text", "Download catalogue (PDF)"));
        d.add(url("social.instagram", "General", "Instagram link"));
        d.add(url("social.facebook", "General", "Facebook link"));
        d.add(url("social.linkedin", "General", "LinkedIn link"));
        d.add(url("social.youtube", "General", "YouTube link"));
        d.add(t("cta.title", "General", "Bottom banner: heading", "Looking for a reliable socks supplier?"));
        d.add(area("cta.body", "General", "Bottom banner: text",
                "Share your requirement — designs, quantity and destination — and we'll send a quotation."));

        // ---------------- Home ----------------
        d.add(t("home.kicker", "Home", "Hero: small label", "Socks supplier · India & export"));
        d.add(t("home.title", "Home", "Hero: main heading", "Quality socks for retailers, distributors and importers"));
        d.add(area("home.lead", "Home", "Hero: paragraph",
                "RS Vediq International supplies everyday, fashion, sports, school and kids socks to buyers across "
                        + "India and worldwide — in ready designs or made to order under your own brand."));
        d.add(lines("home.facts", "Home", "Hero: key facts (one per line)",
                "IEC registered exporter\nGST registered\nOEM & private label"));
        d.add(new Def("home.hero_images", "Home", "Hero: 4 collage photos", "IMAGES",
                "/img/s01.jpg\n/img/s24.jpg\n/img/s45.jpg\n/img/s59.jpg", "Choose exactly 4 photos.", true));
        d.add(t("home.buy.title", "Home", "'Two ways to buy': heading", "Two ways to buy from us"));
        d.add(area("home.buy.lead", "Home", "'Two ways to buy': text",
                "Whether you sell in India or import abroad, we have a simple process for you."));
        d.add(t("home.range.title", "Home", "'Our range': heading", "Our range"));
        d.add(area("home.range.lead", "Home", "'Our range': text",
                "Everyday, fashion, sports, school and kids socks for every buyer."));
        d.add(t("home.who.title", "Home", "'Who we supply': heading", "Who we supply"));
        d.add(area("home.who.lead", "Home", "'Who we supply': text",
                "Buyers of every size, from a single store to an import house."));
        d.add(t("home.why.title", "Home", "'Why buyers work with us': heading", "Why buyers work with us"));
        d.add(t("home.steps.title", "Home", "'How an order works': heading", "How an order works"));
        d.add(t("home.testimonials.title", "Home", "'Testimonials': heading", "What our buyers say"));

        // ---------------- Products ----------------
        d.add(t("products.title", "Products", "Page heading", "Product range"));
        d.add(area("products.lead", "Products", "Intro text",
                "Every style can be made in your colours, sizes and pack format. Ask for our latest catalogue and price list."));
        d.add(area("products.note", "Products", "Small note under products",
                "Specifications shown are a standard range; final yarn, GSM and packing are confirmed per order."));
        d.add(t("products.extra.title", "Products", "Extra card: heading", "Also made to order"));
        d.add(area("products.extra.body", "Products", "Extra card: text",
                "Woollen & thermal socks and compression socks — share your requirement and we'll quote."));
        d.add(t("designs.title", "Products", "Design catalogue: heading", "Design catalogue"));
        d.add(area("designs.lead", "Products", "Design catalogue: text",
                "Each design comes in the colour options shown. Tap a design to enlarge, and quote its number in your inquiry."));
        d.add(new Def("designs.code_prefix", "Products", "Design code prefix", "TEXT", "RSV-",
                "New designs get codes like RSV-160. Change only if you want a new series.", false));

        // ---------------- Wholesale ----------------
        d.add(t("wholesale.title", "Wholesale", "Page heading", "Wholesale supply across India"));
        d.add(area("wholesale.lead", "Wholesale", "Intro text",
                "Reliable stock for shops, distributors, school and corporate uniform suppliers, and marketplace sellers."));
        d.add(t("wholesale.cta", "Wholesale", "Button text", "Ask for wholesale price list"));
        d.add(img("wholesale.image", "Wholesale", "Banner photo", "/img/plain-socks.jpg"));
        d.add(t("wholesale.who.title", "Wholesale", "List 1 heading", "Who we supply"));
        d.add(t("wholesale.get.title", "Wholesale", "List 2 heading", "What you get"));
        d.add(t("wholesale.terms.title", "Wholesale", "Terms table heading", "Typical wholesale terms"));

        // ---------------- Export ----------------
        d.add(t("export.title", "Export", "Page heading", "Socks export from India"));
        d.add(area("export.lead", "Export", "Intro text",
                "We work with importers, brands, wholesalers and retail chains abroad — from the first sample to the shipping documents."));
        d.add(t("export.cta", "Export", "Button text", "Send an export inquiry"));
        d.add(t("export.services.title", "Export", "Services heading", "Export services"));
        d.add(t("export.price.title", "Export", "Price terms heading", "Price terms"));
        d.add(t("export.price.note", "Export", "Price terms note", "Payment by T/T or Letter of Credit, agreed per order."));
        d.add(t("export.docs.title", "Export", "Documents heading", "Shipping documents"));
        d.add(t("export.regs.title", "Export", "Registrations heading", "Registrations"));
        d.add(t("export.regs.note", "Export", "Registrations note", "Copies available to buyers on request."));
        d.add(t("export.markets.title", "Export", "Markets heading", "We welcome inquiries from"));

        // ---------------- OEM ----------------
        d.add(t("oem.title", "OEM", "Page heading", "OEM & private label socks"));
        d.add(area("oem.lead", "OEM", "Intro text",
                "Launch your own sock line. We make it to your design and pack it under your brand."));
        d.add(t("oem.cta", "OEM", "Button text", "Start a custom order"));
        d.add(img("oem.image", "OEM", "Banner photo", "/img/oem-socks.jpg"));
        d.add(t("oem.customise.title", "OEM", "Cards heading", "What we can customise"));
        d.add(t("oem.steps.title", "OEM", "Steps heading", "From idea to shelf"));

        // ---------------- About ----------------
        d.add(t("about.title", "About", "Page heading", "About RS Vediq International"));
        d.add(area("about.lead", "About", "Intro text",
                "An Indian trading and export company bringing well-made, honestly priced products to buyers at home and abroad."));
        d.add(area("about.body", "About", "Paragraphs (blank line between paragraphs)",
                "Socks are one of our core lines. We source and supply everyday, sports and seasonal socks, and develop "
                        + "custom ranges for brands that want their own label.\n\nWe keep things simple: clear specifications, "
                        + "samples before bulk, transparent pricing and steady communication through every order."));
        d.add(t("about.values.title", "About", "Values box heading", "What we stand for"));
        d.add(t("about.beyond.title", "About", "Bottom band heading", "Beyond socks"));
        d.add(area("about.beyond.body", "About", "Bottom band text",
                "RS Vediq International also deals in herbal products and home décor items. Ask us if you'd like to "
                        + "combine lines in one shipment."));

        // ---------------- Contact ----------------
        d.add(t("contact.title", "Contact", "Page heading", "Request a quote"));
        d.add(area("contact.lead", "Contact", "Intro text",
                "Tell us what you need. We reply with pricing, minimums and sample details."));
        d.add(lines("contact.form_types", "Contact", "Form: inquiry types (one per line)",
                "Domestic wholesale\nExport order\nOEM / private label"));
        d.add(area("contact.success", "Contact", "Message after the form is sent",
                "Thank you! We have received your enquiry and will reply within one working day."));
        d.add(new Def("contact.show_map", "Contact", "Show Google map of the office address", "BOOLEAN", "false",
                "Uses the office address from the General tab.", true));
        d.add(t("contact.faq.title", "Contact", "FAQ heading", "Frequently asked questions"));

        // ---------------- SEO ----------------
        d.add(t("seo.title", "SEO", "Browser tab / Google title", "RS Vediq International – Socks Manufacturer, Wholesale & Export"));
        d.add(area("seo.description", "SEO", "Google description",
                "RS Vediq International supplies everyday, fashion, sports, school and kids socks for wholesale in India "
                        + "and export worldwide. OEM and private label welcome."));

        d.add(new Def("seo.og_image", "SEO", "Share image (WhatsApp / Facebook preview)", "IMAGE", "/img/s01.jpg",
                "Shown when someone shares your website link.", true));
        d.add(new Def("seo.ga_id", "SEO", "Google Analytics 4 ID (optional)", "TEXT", "",
                "Looks like G-ABC123XYZ. Leave empty if you do not use Google Analytics.", true));

        // ---------------- Documents (quotation / order pages) ----------------
        d.add(new Def("company.gst", "Documents", "GST number (printed on quotations)", "TEXT", "", null, false));
        d.add(new Def("company.iec", "Documents", "IEC number (printed on quotations)", "TEXT", "", null, false));
        d.add(new Def("quote.default_terms", "Documents", "Default quotation terms", "TEXTAREA",
                "Prices are per pair unless stated otherwise.\n"
                        + "Domestic: advance payment for the first order; terms for regular buyers by discussion.\n"
                        + "Export: payment by T/T or Letter of Credit, as agreed.\n"
                        + "Bulk production starts after sample approval. Final yarn, GSM and packing as per the approved sample.",
                "Pre-filled on every new quotation; you can change it per quotation.", false));
        d.add(new Def("quote.bank_details", "Documents", "Bank details (printed on quotations)", "TEXTAREA", "",
                "Account name, bank, account number, IFSC / SWIFT.", false));
        d.add(new Def("quote.footer", "Documents", "Quotation footer line", "TEXT", "Thank you for your enquiry. We look forward to working with you.", null, false));

        // ---------------- Language ----------------
        d.add(new Def("i18n.hindi_enabled", "Language", "Show the English / हिंदी switch on the website", "BOOLEAN", "true",
                "Hindi texts are typed in the हिंदी boxes on each tab. Empty Hindi boxes show the English text.", true));

        // ---------------- Notifications (private) ----------------
        d.add(new Def("notify.email", "Notifications", "Send new enquiries to (email)", "EMAIL", "rsvediq2020@gmail.com",
                "One or more emails, separated by commas. Needs MAIL_HOST set on the server.", false));
        d.add(new Def("notify.enabled", "Notifications", "Email me for every new enquiry", "BOOLEAN", "true", null, false));
        d.add(new Def("notify.autoreply", "Notifications", "Send an automatic thank-you email to the buyer", "BOOLEAN", "false",
                "Only when the buyer gave an email address.", false));
        d.add(new Def("notify.autoreply_subject", "Notifications", "Thank-you email: subject", "TEXT",
                "We received your enquiry – RS Vediq International", null, false));
        d.add(new Def("notify.autoreply_text", "Notifications", "Thank-you email: text", "TEXTAREA",
                "Dear {name},\n\nThank you for your enquiry (reference {reference}). Our team will reply with prices, "
                        + "minimums and sample details within one working day.\n\nFor anything urgent, WhatsApp us on +91 81300 14332.\n\n"
                        + "Regards,\n{company}",
                "You can use {name}, {reference} and {company} in the text.", false));
        return d;
    }

    private static Def t(String key, String group, String label, String value) {
        return new Def(key, group, label, "TEXT", value, null, true);
    }

    private static Def area(String key, String group, String label, String value) {
        return new Def(key, group, label, "TEXTAREA", value, null, true);
    }

    private static Def lines(String key, String group, String label, String value) {
        return new Def(key, group, label, "LINES", value, null, true);
    }

    private static Def url(String key, String group, String label) {
        return new Def(key, group, label, "TEXT", "", "Full link starting with https://. Leave empty to hide the icon.", true);
    }

    private static Def img(String key, String group, String label, String value) {
        return new Def(key, group, label, "IMAGE", value, null, true);
    }
}
