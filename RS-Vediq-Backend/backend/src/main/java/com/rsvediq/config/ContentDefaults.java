package com.rsvediq.config;

import java.util.List;

/** First-time content for the repeating website blocks (copied from the original website). */
public final class ContentDefaults {

    private ContentDefaults() {
    }

    /** section, title, body, icon, linkLabel, linkUrl */
    public record Item(String section, String title, String body, String icon, String linkLabel, String linkUrl) {
        static Item of(String section, String title) {
            return new Item(section, title, null, null, null, null);
        }

        static Item of(String section, String title, String body) {
            return new Item(section, title, body, null, null, null);
        }

        static Item icon(String section, String title, String body, String icon) {
            return new Item(section, title, body, icon, null, null);
        }
    }

    public static final List<Item> ALL = List.of(
            // Home - stats
            Item.of("HOME_STATS", "58+", "ready designs"),
            Item.of("HOME_STATS", "11", "product categories"),
            Item.of("HOME_STATS", "India + export", "wholesale & international"),
            Item.of("HOME_STATS", "OEM", "your logo & packaging"),

            // Home - two ways to buy
            new Item("HOME_BUY_WAYS", "Domestic wholesale",
                    "For retailers, distributors, uniform suppliers and online sellers in India. GST invoicing, assorted cartons and pan-India dispatch.",
                    "home", "Wholesale details →", "#wholesale"),
            new Item("HOME_BUY_WAYS", "Export orders",
                    "For importers, brands and chain stores abroad. Export-grade packing, full shipping documents and FOB / CIF quotations.",
                    "globe", "Export details →", "#export"),

            // Home - who we supply
            Item.icon("HOME_WHO", "Retail stores", null, "store"),
            Item.icon("HOME_WHO", "Distributors", null, "truck"),
            Item.icon("HOME_WHO", "Online sellers", null, "laptop"),
            Item.icon("HOME_WHO", "Schools & uniforms", null, "school"),
            Item.icon("HOME_WHO", "Corporate gifting", null, "gift"),
            Item.icon("HOME_WHO", "Importers", null, "ship"),

            // Home - why us
            Item.icon("HOME_WHY", "Consistent quality",
                    "Yarn, size and colour checked against the approved sample before packing.", "shield"),
            Item.icon("HOME_WHY", "Flexible quantities",
                    "Workable minimums for new retailers, scalable volumes for distributors and importers.", "chart"),
            Item.icon("HOME_WHY", "Your brand, your pack",
                    "Logo knitted into the cuff or sole, custom header cards, labels and barcodes.", "tag"),
            Item.icon("HOME_WHY", "Clear communication",
                    "One point of contact, written quotations and regular updates from sample to dispatch.", "chat"),

            // Home - steps
            Item.of("HOME_STEPS", "Inquiry", "Share styles, sizes, quantity and destination."),
            Item.of("HOME_STEPS", "Quotation & sample", "We send pricing and samples for approval."),
            Item.of("HOME_STEPS", "Production", "Bulk run against the approved sample, with checks in-line."),
            Item.of("HOME_STEPS", "Packing & dispatch", "Packed to your spec and shipped with full documents."),

            // Wholesale
            Item.of("WHOLESALE_WHO", "Retail stores and footwear shops"),
            Item.of("WHOLESALE_WHO", "Distributors and stockists"),
            Item.of("WHOLESALE_WHO", "School & corporate uniform suppliers"),
            Item.of("WHOLESALE_WHO", "Online sellers (Amazon, Flipkart, Meesho and own stores)"),
            Item.of("WHOLESALE_WHO", "Gyms, sports academies and event organisers"),
            Item.of("WHOLESALE_GET", "GST invoice with every order"),
            Item.of("WHOLESALE_GET", "Assorted colour and size cartons"),
            Item.of("WHOLESALE_GET", "Ready-to-sell packs with barcode on request"),
            Item.of("WHOLESALE_GET", "Dispatch by transport or courier, pan-India"),
            Item.of("WHOLESALE_GET", "Repeat orders on the same approved specs"),
            Item.of("WHOLESALE_TERMS", "Minimum order", "By style and pack — shared with the price list"),
            Item.of("WHOLESALE_TERMS", "Packing", "Pairs in polybag or with header card; 12-pair inner boxes; master cartons"),
            Item.of("WHOLESALE_TERMS", "Payment", "Advance for first order; terms for regular buyers by discussion"),
            Item.of("WHOLESALE_TERMS", "Dispatch", "Ready stock quickly; custom colours after sample approval"),

            // Export
            Item.of("EXPORT_SERVICES", "Pre-shipment samples and counter samples"),
            Item.of("EXPORT_SERVICES", "Sizing to EU, UK and US charts"),
            Item.of("EXPORT_SERVICES", "Export-grade cartons with shipping marks"),
            Item.of("EXPORT_SERVICES", "Third-party inspection or lab tests arranged on request"),
            Item.of("EXPORT_SERVICES", "Sea and air shipments, LCL or FCL"),
            Item.of("EXPORT_PRICE_TERMS", "EXW", "Collected from our facility"),
            Item.of("EXPORT_PRICE_TERMS", "FOB", "Delivered on board at an Indian port"),
            Item.of("EXPORT_PRICE_TERMS", "CIF / CFR", "Freight (and insurance) to your port"),
            Item.of("EXPORT_DOCS", "Commercial invoice"),
            Item.of("EXPORT_DOCS", "Packing list"),
            Item.of("EXPORT_DOCS", "Certificate of origin"),
            Item.of("EXPORT_DOCS", "Bill of lading / airway bill"),
            Item.of("EXPORT_DOCS", "Inspection or test report, when required by the buyer"),
            Item.of("EXPORT_REGISTRATIONS", "Importer Exporter Code (IEC)"),
            Item.of("EXPORT_REGISTRATIONS", "GST registration"),
            Item.of("EXPORT_REGISTRATIONS", "PAN"),
            Item.of("EXPORT_REGISTRATIONS", "AD code registered with our bank"),
            Item.of("EXPORT_MARKETS", "USA"),
            Item.of("EXPORT_MARKETS", "United Kingdom"),
            Item.of("EXPORT_MARKETS", "European Union"),
            Item.of("EXPORT_MARKETS", "UAE & GCC"),
            Item.of("EXPORT_MARKETS", "Australia"),
            Item.of("EXPORT_MARKETS", "Africa"),
            Item.of("EXPORT_MARKETS", "South-East Asia"),

            // OEM
            Item.of("OEM_CUSTOMISE", "Design", "Colours, stripes, patterns, jacquard motifs and logo knitted into cuff, leg or sole."),
            Item.of("OEM_CUSTOMISE", "Material", "Combed cotton, bamboo, merino blend, polyester, nylon and spandex in your chosen mix."),
            Item.of("OEM_CUSTOMISE", "Construction", "Length, cushioning, arch support, mesh zones and seamless or linked toes."),
            Item.of("OEM_CUSTOMISE", "Packaging", "Header cards, wrap bands, boxes, hang tags, care labels and barcodes in your branding."),
            Item.of("OEM_STEPS", "Brief", "Send artwork, a reference sock or just an idea."),
            Item.of("OEM_STEPS", "Tech pack", "We confirm yarn, size chart and pantone colours."),
            Item.of("OEM_STEPS", "Sample", "Proto sample for your fit and colour approval."),
            Item.of("OEM_STEPS", "Bulk & pack", "Production and branded packing to your order."),

            // About
            Item.of("ABOUT_VALUES", "Quality you can repeat", "every bulk order matches its approved sample."),
            Item.of("ABOUT_VALUES", "Fair dealing", "written quotes, no hidden charges."),
            Item.of("ABOUT_VALUES", "Reliability", "realistic timelines, kept."),
            Item.of("ABOUT_VALUES", "Long-term partnerships", "we grow with our buyers."),

            // Contact - FAQ (answers taken from the website's own terms)
            Item.of("CONTACT_FAQ", "What is the minimum order quantity?",
                    "It depends on the style and pack. Minimums are shared with our price list — send us the designs you like and we will confirm."),
            Item.of("CONTACT_FAQ", "Can I get samples before a bulk order?",
                    "Yes. We send samples for your approval first, and the bulk order is produced against the approved sample."),
            Item.of("CONTACT_FAQ", "Can you make socks under my own brand?",
                    "Yes. We offer OEM and private label: your design, logo, colours and branded packaging such as header cards, wrap bands and boxes."),
            Item.of("CONTACT_FAQ", "Which payment terms do you accept?",
                    "In India: advance for the first order, with terms for regular buyers by discussion. Export: T/T or Letter of Credit, agreed per order."),
            Item.of("CONTACT_FAQ", "Do you ship outside India?",
                    "Yes. We ship by sea and air (LCL or FCL) with full export documents, on EXW, FOB or CIF / CFR terms.")
    );
}
