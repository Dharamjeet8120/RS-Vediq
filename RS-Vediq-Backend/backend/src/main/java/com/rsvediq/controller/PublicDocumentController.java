package com.rsvediq.controller;

import com.rsvediq.dto.HistoryEntry;
import com.rsvediq.dto.LineItem;
import com.rsvediq.entity.OrderStatus;
import com.rsvediq.entity.Post;
import com.rsvediq.entity.Quotation;
import com.rsvediq.entity.QuotationStatus;
import com.rsvediq.entity.SalesOrder;
import com.rsvediq.service.OrderService;
import com.rsvediq.service.PostService;
import com.rsvediq.service.QuotationService;
import com.rsvediq.service.SettingService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pages buyers open from a shared link (no login, unguessable token):
 * /quote/{token} — the quotation, printable / save as PDF, with an Accept button
 * /track/{token} — live order status timeline
 * plus the full text of a news article for the website.
 */
@RestController
public class PublicDocumentController {

    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private final QuotationService quotations;
    private final OrderService orders;
    private final PostService posts;
    private final SettingService settings;

    public PublicDocumentController(QuotationService quotations, OrderService orders, PostService posts, SettingService settings) {
        this.quotations = quotations;
        this.orders = orders;
        this.posts = posts;
        this.settings = settings;
    }

    @GetMapping("/api/public/posts/{slug}")
    public Map<String, Object> post(@PathVariable String slug) {
        Post p = posts.publicGet(slug);
        return Map.of("title", p.getTitle(), "slug", p.getSlug(), "excerpt", p.getExcerpt() == null ? "" : p.getExcerpt(),
                "body", p.getBody() == null ? "" : p.getBody(), "coverImage", p.getCoverImage() == null ? "" : p.getCoverImage(),
                "publishedAt", String.valueOf(p.getPublishedAt()));
    }

    @PostMapping("/api/public/quotes/{token}/accept")
    public Map<String, Object> accept(@PathVariable String token) {
        Quotation q = quotations.accept(token);
        return Map.of("ok", true, "status", q.getStatus().name());
    }

    @GetMapping("/quote/{token}")
    public ResponseEntity<String> quote(@PathVariable String token) {
        Quotation q;
        try {
            q = quotations.byToken(token);
        } catch (RuntimeException e) {
            return notFound("Quotation not found", "This quotation link is not valid. Please ask us for a new link.");
        }
        List<LineItem> items = quotations.items(q);
        String cur = q.getCurrency();
        StringBuilder rows = new StringBuilder();
        int n = 1;
        for (LineItem i : items) {
            rows.append("<tr><td>").append(n++).append("</td><td><b>").append(h(i.description())).append("</b>")
                    .append(i.code() != null ? "<div class=m>" + h(i.code()) + "</div>" : "").append("</td><td class=r>")
                    .append(i.qty() == null ? "" : num(i.qty())).append(' ').append(h(i.unit() == null ? "" : i.unit()))
                    .append("</td><td class=r>").append(i.rate() == null ? "—" : money(i.rate(), cur)).append("</td><td class=r>")
                    .append(i.rate() == null ? "—" : money(i.amount(), cur)).append("</td></tr>");
        }
        BigDecimal disc = q.getSubtotal().multiply(q.getDiscountPct()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal tax = q.getSubtotal().subtract(disc).multiply(q.getTaxPct()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        StringBuilder tot = new StringBuilder("<tr><td>Subtotal</td><td class=r>" + money(q.getSubtotal(), cur) + "</td></tr>");
        if (q.getDiscountPct().signum() > 0) {
            tot.append("<tr><td>Discount (").append(num(q.getDiscountPct())).append("%)</td><td class=r>− ").append(money(disc, cur)).append("</td></tr>");
        }
        if (q.getTaxPct().signum() > 0) {
            tot.append("<tr><td>GST / tax (").append(num(q.getTaxPct())).append("%)</td><td class=r>").append(money(tax, cur)).append("</td></tr>");
        }
        if (q.getShipping().signum() > 0) {
            tot.append("<tr><td>Freight / shipping</td><td class=r>").append(money(q.getShipping(), cur)).append("</td></tr>");
        }
        tot.append("<tr class=g><td>Total</td><td class=r>").append(money(q.getTotal(), cur)).append("</td></tr>");

        boolean expired = q.getValidUntil() != null && q.getValidUntil().isBefore(LocalDate.now());
        String action;
        if (q.getStatus() == QuotationStatus.ACCEPTED) {
            action = "<div class='ok'>✓ Accepted" + (q.getAcceptedAt() != null ? " on " + q.getAcceptedAt().format(D) : "") + ". We will send the order confirmation shortly.</div>";
        } else if (q.getStatus() == QuotationStatus.SENT && !expired) {
            action = "<button class='btn' id='acc'>Accept this quotation</button>";
        } else if (expired) {
            action = "<div class='warn'>This quotation has expired. Please ask us for an updated price.</div>";
        } else {
            action = "";
        }
        String wa = settings.value("contact.whatsapp", "").replaceAll("\\D", "");
        String body = header()
                + "<div class='doc-h'><div><div class='k'>QUOTATION</div><h1>" + h(q.getNumber()) + "</h1>"
                + "<div class=m>Date: " + q.getCreatedAt().format(D)
                + (q.getValidUntil() != null ? " · Valid until: " + q.getValidUntil().format(D) : "")
                + (q.getPriceTerms() != null ? " · Price terms: " + h(q.getPriceTerms()) : "") + "</div></div>"
                + "<div class='to'><div class='k'>To</div><b>" + h(q.getBuyerName()) + "</b>"
                + line(q.getBuyerCompany()) + line(q.getBuyerAddress()) + line(q.getBuyerEmail()) + line(q.getBuyerPhone()) + "</div></div>"
                + "<table class='items'><thead><tr><th>#</th><th>Item</th><th class=r>Qty</th><th class=r>Rate</th><th class=r>Amount</th></tr></thead><tbody>"
                + rows + "</tbody></table><table class='tot'>" + tot + "</table>"
                + block("Terms", q.getTerms()) + block("Bank details", settings.value("quote.bank_details", ""))
                + "<p class='foot'>" + h(settings.value("quote.footer", "")) + "</p>"
                + "<div class='bar noprint'>" + action + "<button class='btn ghost' onclick='window.print()'>Print / Save as PDF</button>"
                + (wa.isEmpty() ? "" : "<a class='btn ghost' href='https://wa.me/" + wa + "?text=" + url("Hello, about quotation " + q.getNumber()) + "'>WhatsApp us</a>")
                + "</div>"
                + "<script>var a=document.getElementById('acc');if(a)a.onclick=function(){if(!confirm('Accept quotation " + h(q.getNumber())
                + "?'))return;a.disabled=true;fetch('/api/public/quotes/" + h(token) + "/accept',{method:'POST'}).then(function(r){return r.json()})"
                + ".then(function(d){if(d.ok)location.reload();else{alert(d.message||'Could not accept');a.disabled=false}})"
                + ".catch(function(){alert('Network error');a.disabled=false})}</script>";
        return page("Quotation " + q.getNumber(), body);
    }

    @GetMapping("/track/{token}")
    public ResponseEntity<String> track(@PathVariable String token) {
        SalesOrder o;
        try {
            o = orders.byToken(token);
        } catch (RuntimeException e) {
            return notFound("Order not found", "This tracking link is not valid. Please contact us.");
        }
        List<HistoryEntry> hist = orders.history(o);
        StringBuilder steps = new StringBuilder("<ol class='steps'>");
        List<OrderStatus> flow = List.of(OrderStatus.CONFIRMED, OrderStatus.IN_PRODUCTION, OrderStatus.QUALITY_CHECK,
                OrderStatus.PACKED, OrderStatus.DISPATCHED, OrderStatus.DELIVERED);
        int current = flow.indexOf(o.getStatus());
        if (o.getStatus() == OrderStatus.CANCELLED) {
            steps.append("<li class='x'><b>Cancelled</b></li>");
        } else if (o.getStatus() == OrderStatus.SAMPLE) {
            steps.append("<li class='now'><b>Sample stage</b><span>Your samples are being prepared / reviewed.</span></li>");
        }
        for (int i = 0; i < flow.size() && o.getStatus() != OrderStatus.CANCELLED; i++) {
            OrderStatus s = flow.get(i);
            String when = hist.stream().filter(e -> s.name().equals(e.status())).reduce((a, b) -> b)
                    .map(e -> e.at().toLocalDate().format(D) + (e.note() != null ? " · " + h(e.note()) : "")).orElse("");
            String cls = current < 0 ? "" : i < current ? "done" : i == current ? "now" : "";
            steps.append("<li class='").append(cls).append("'><b>").append(s.getLabel()).append("</b><span>").append(when).append("</span></li>");
        }
        steps.append("</ol>");
        StringBuilder info = new StringBuilder("<dl class='kv'>");
        kv(info, "Order date", o.getOrderDate() == null ? null : o.getOrderDate().format(D));
        kv(info, "Expected dispatch", o.getExpectedDispatch() == null ? null : o.getExpectedDispatch().format(D));
        kv(info, "Dispatched on", o.getDispatchedOn() == null ? null : o.getDispatchedOn().format(D));
        kv(info, "Transporter / courier", o.getTransporter());
        kv(info, "Tracking / LR / BL no.", o.getTrackingNumber());
        info.append("</dl>");
        String body = header()
                + "<div class='doc-h'><div><div class='k'>ORDER STATUS</div><h1>" + h(o.getNumber()) + "</h1>"
                + "<div class=m>" + h(o.getBuyerName()) + (o.getBuyerCompany() != null ? " · " + h(o.getBuyerCompany()) : "") + "</div></div>"
                + "<div class='badge'>" + h(o.getStatus().getLabel()) + "</div></div>"
                + steps + info
                + (o.getTrackingUrl() != null ? "<p><a class='btn' href='" + h(o.getTrackingUrl()) + "' target='_blank' rel='noopener'>Track shipment</a></p>" : "")
                + block("Note from us", o.getBuyerNote())
                + "<p class='foot'>Questions? " + h(settings.value("contact.email", "")) + " · "
                + h(settings.value("contact.phones", "").split("\n")[0]) + "</p>";
        return page("Order " + o.getNumber(), body);
    }

    // ------------------------------------------------------------------ html helpers

    private String header() {
        String logo = settings.value("company.logo", "/img/logo.png");
        String gst = settings.value("company.gst", "");
        String iec = settings.value("company.iec", "");
        return "<header class='co'><img src='" + h(logo) + "' alt=''><div><b>" + h(settings.value("company.name", "RS Vediq International"))
                + "</b><div class=m>" + h(settings.value("contact.address", "").replace("\n", ", ")) + "</div><div class=m>"
                + h(settings.value("contact.email", "")) + " · " + h(settings.value("contact.phones", "").replace("\n", " · ")) + "</div>"
                + (gst.isEmpty() && iec.isEmpty() ? "" : "<div class=m>" + (gst.isEmpty() ? "" : "GSTIN " + h(gst)) + (gst.isEmpty() || iec.isEmpty() ? "" : " · ")
                + (iec.isEmpty() ? "" : "IEC " + h(iec)) + "</div>") + "</div></header>";
    }

    private static ResponseEntity<String> page(String title, String body) {
        String html = "<!DOCTYPE html><html lang='en'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<meta name='robots' content='noindex'><title>" + h(title) + "</title><style>" + CSS + "</style></head><body><main class='paper'>"
                + body + "</main></body></html>";
        return ResponseEntity.ok().contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noStore()).header("X-Robots-Tag", "noindex").body(html);
    }

    private static ResponseEntity<String> notFound(String title, String msg) {
        ResponseEntity<String> r = page(title, "<h1>" + h(title) + "</h1><p>" + h(msg) + "</p>");
        return ResponseEntity.status(404).headers(r.getHeaders()).body(r.getBody());
    }

    private static String block(String title, String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        return "<div class='blk'><div class='k'>" + h(title) + "</div><p>" + h(text).replace("\n", "<br>") + "</p></div>";
    }

    private static String line(String v) {
        return v == null || v.isBlank() ? "" : "<div>" + h(v) + "</div>";
    }

    private static void kv(StringBuilder b, String k, String v) {
        if (v != null && !v.isBlank()) {
            b.append("<dt>").append(h(k)).append("</dt><dd>").append(h(v)).append("</dd>");
        }
    }

    private static String money(BigDecimal v, String cur) {
        Locale loc = "INR".equals(cur) ? Locale.forLanguageTag("en-IN") : Locale.US;
        NumberFormat f = NumberFormat.getNumberInstance(loc);
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        String sym = switch (cur) {
            case "INR" -> "₹";
            case "USD" -> "$";
            case "EUR" -> "€";
            case "GBP" -> "£";
            default -> cur + " ";
        };
        return sym + f.format(v);
    }

    private static String num(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString();
    }

    private static String url(String s) {
        return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    static String h(String v) {
        if (v == null) {
            return "";
        }
        return v.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static final String CSS = """
            *{box-sizing:border-box}body{margin:0;background:#eef2f7;font:15px/1.55 system-ui,-apple-system,Segoe UI,Roboto,sans-serif;color:#1b1d24}
            .paper{max-width:860px;margin:28px auto;background:#fff;border-radius:14px;padding:36px 40px;box-shadow:0 12px 40px -18px rgba(15,47,94,.35)}
            .co{display:flex;gap:16px;align-items:center;border-bottom:3px solid #1d5fb8;padding-bottom:16px;margin-bottom:22px}
            .co img{width:70px;height:70px;object-fit:contain}.co b{font-size:20px}
            .m{color:#5b5f6a;font-size:13.5px}.k{font-size:12px;letter-spacing:.12em;color:#a8731f;font-weight:700}
            h1{margin:2px 0 4px;font-size:26px}
            .doc-h{display:flex;justify-content:space-between;gap:20px;flex-wrap:wrap;margin-bottom:20px}
            .to{background:#f5f8fc;border-radius:10px;padding:12px 16px;min-width:240px}
            table{width:100%;border-collapse:collapse}
            .items th{background:#0f2f5e;color:#fff;text-align:left;padding:9px 10px;font-size:13px}
            .items td{padding:10px;border-bottom:1px solid #e6e9ef;vertical-align:top}
            .r{text-align:right;white-space:nowrap}
            .tot{width:auto;margin:14px 0 0 auto;min-width:300px}.tot td{padding:6px 10px}
            .tot .g td{font-weight:800;font-size:18px;border-top:2px solid #1b1d24}
            .blk{margin-top:22px}.blk p{margin:4px 0 0;color:#3b3f48}
            .foot{margin-top:26px;color:#5b5f6a;font-size:13.5px;text-align:center}
            .bar{display:flex;gap:10px;flex-wrap:wrap;justify-content:center;margin-top:26px;padding-top:18px;border-top:1px solid #e6e9ef}
            .btn{display:inline-flex;align-items:center;min-height:44px;padding:0 18px;border-radius:10px;background:#a8731f;color:#fff;border:0;font:600 15px system-ui;text-decoration:none;cursor:pointer}
            .btn.ghost{background:#fff;color:#1b1d24;border:2px solid #1b1d24}
            .ok{background:#e4f5ea;color:#14532d;padding:10px 14px;border-radius:10px;font-weight:600}
            .warn{background:#fff5e0;color:#7a4f0d;padding:10px 14px;border-radius:10px;font-weight:600}
            .badge{align-self:flex-start;background:#e8f1ff;color:#174f9b;font-weight:700;padding:6px 14px;border-radius:99px}
            .steps{list-style:none;padding:0;margin:10px 0 24px;border-left:3px solid #e6e9ef}
            .steps li{position:relative;padding:4px 0 16px 24px;color:#8a93a3}
            .steps li::before{content:"";position:absolute;left:-9px;top:6px;width:15px;height:15px;border-radius:50%;background:#fff;border:3px solid #cfd6e1}
            .steps li b{display:block;color:#5b5f6a}.steps li span{font-size:13px}
            .steps li.done::before{background:#1f8a4c;border-color:#1f8a4c}.steps li.done b{color:#1b1d24}
            .steps li.now::before{background:#a8731f;border-color:#a8731f;box-shadow:0 0 0 5px #fbf1e1}.steps li.now b{color:#a8731f}
            .steps li.x b{color:#c23a32}
            .kv{display:grid;grid-template-columns:200px 1fr;gap:6px 16px}.kv dt{color:#5b5f6a}.kv dd{margin:0;font-weight:600}
            @media(max-width:640px){.paper{margin:0;border-radius:0;padding:22px 16px}.kv{grid-template-columns:1fr}.items th:first-child,.items td:first-child{display:none}}
            @media print{body{background:#fff}.paper{box-shadow:none;margin:0;max-width:none;padding:0}.noprint{display:none}}
            """;
}
