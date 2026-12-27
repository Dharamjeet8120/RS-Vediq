package com.rsvediq.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.rsvediq.dto.Dtos.QuotationRequest;
import com.rsvediq.dto.LineItem;
import com.rsvediq.entity.Enquiry;
import com.rsvediq.entity.Quotation;
import com.rsvediq.entity.QuotationStatus;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.BuyerRepository;
import com.rsvediq.repository.EnquiryRepository;
import com.rsvediq.repository.QuotationRepository;
import com.rsvediq.util.Json;
import com.rsvediq.util.Texts;
import com.rsvediq.util.Tokens;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Quotations: create from an enquiry, price the lines, share by link, buyer accepts online. */
@Service
public class QuotationService {

    static final TypeReference<List<LineItem>> ITEMS = new TypeReference<>() { };
    private static final Set<String> CURRENCIES = Set.of("INR", "USD", "EUR", "GBP", "AED");

    private final QuotationRepository repo;
    private final EnquiryRepository enquiries;
    private final BuyerRepository buyers;
    private final SettingService settings;
    private final NotificationService notifications;
    private final ActivityService activity;

    public QuotationService(QuotationRepository repo, EnquiryRepository enquiries, BuyerRepository buyers,
                            SettingService settings, NotificationService notifications, ActivityService activity) {
        this.repo = repo;
        this.enquiries = enquiries;
        this.buyers = buyers;
        this.settings = settings;
        this.notifications = notifications;
        this.activity = activity;
    }

    public Page<Quotation> search(QuotationStatus status, String q, int page, int size) {
        return repo.search(status, Texts.clean(q), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    public Quotation get(Long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Quotation"));
    }

    /** A pre-filled draft from an enquiry: buyer details + the designs from the enquiry list. */
    public Map<String, Object> draftFromEnquiry(Long enquiryId) {
        Enquiry e = enquiries.findById(enquiryId).orElseThrow(() -> ApiException.notFound("Enquiry"));
        List<LineItem> items = new ArrayList<>();
        for (com.rsvediq.dto.CartItem c : Json.readList(e.getItems(), new TypeReference<List<com.rsvediq.dto.CartItem>>() { })) {
            items.add(new LineItem(c.code(), c.name(), c.qty() == null ? null : BigDecimal.valueOf(c.qty()), "pairs", null));
        }
        if (items.isEmpty()) {
            BigDecimal qty = null;
            try {
                qty = e.getQuantity() == null ? null : new BigDecimal(e.getQuantity().replaceAll("[^0-9.]", ""));
            } catch (NumberFormatException ignored) {
                // free text quantity
            }
            items.add(new LineItem(null, Texts.orDefault(e.getProduct(), "Socks"), qty, "pairs", null));
        }
        boolean export = e.getInquiryType() != null && e.getInquiryType().toLowerCase().contains("export");
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("enquiryId", e.getId());
        d.put("buyerId", e.getBuyerId());
        d.put("buyerName", e.getName());
        d.put("buyerCompany", e.getCompany());
        d.put("buyerEmail", e.getEmail());
        d.put("buyerPhone", e.getPhone());
        d.put("buyerAddress", e.getLocation());
        d.put("currency", export ? "USD" : "INR");
        d.put("taxPct", export ? 0 : 5);
        d.put("priceTerms", export ? "FOB" : "Ex-works");
        d.put("items", items);
        d.put("terms", settings.value("quote.default_terms", ""));
        d.put("validUntil", LocalDate.now().plusDays(15).toString());
        return d;
    }

    @Transactional
    public Quotation save(Long id, QuotationRequest req) {
        Quotation q = id == null ? new Quotation() : get(id);
        if (id == null) {
            q.setPublicToken(Tokens.random());
        }
        q.setEnquiryId(req.enquiryId());
        q.setBuyerName(req.buyerName().strip());
        q.setBuyerCompany(Texts.clip(req.buyerCompany(), 150));
        q.setBuyerEmail(Texts.clip(req.buyerEmail(), 150));
        q.setBuyerPhone(Texts.clip(req.buyerPhone(), 30));
        q.setBuyerAddress(Texts.clip(req.buyerAddress(), 500));
        Long buyerId = req.buyerId();
        if (buyerId == null && q.getBuyerEmail() != null) {
            buyerId = buyers.findByEmailIgnoreCase(q.getBuyerEmail()).map(b -> b.getId()).orElse(null);
        }
        q.setBuyerId(buyerId);
        String cur = Texts.orDefault(req.currency(), "INR").toUpperCase();
        if (!CURRENCIES.contains(cur)) {
            throw ApiException.badRequest("Currency must be one of " + CURRENCIES);
        }
        q.setCurrency(cur);
        List<LineItem> items = cleanItems(req.items());
        q.setItems(Json.write(items));
        q.setDiscountPct(nz(req.discountPct()));
        q.setTaxPct(nz(req.taxPct()));
        q.setShipping(nz(req.shipping()));
        q.setPriceTerms(Texts.clip(req.priceTerms(), 40));
        q.setTerms(Texts.clip(req.terms(), 4000));
        q.setValidUntil(req.validUntil());
        if (req.status() != null) {
            q.setStatus(req.status());
        }
        totals(q, items);
        repo.save(q);
        if (q.getNumber() == null) {
            q.setNumber("QT-" + LocalDate.now().getYear() + "-" + String.format("%04d", q.getId()));
        }
        if (q.getEnquiryId() != null && id == null) {
            enquiries.findById(q.getEnquiryId()).ifPresent(e -> {
                if (e.getStatus() == com.rsvediq.entity.EnquiryStatus.NEW || e.getStatus() == com.rsvediq.entity.EnquiryStatus.CONTACTED) {
                    e.setStatus(com.rsvediq.entity.EnquiryStatus.QUOTED);
                }
            });
        }
        activity.record(id == null ? "CREATE" : "UPDATE", "Quotation", q.getId(), q.getNumber() + " · " + q.getBuyerName());
        return q;
    }

    @Transactional
    public Quotation setStatus(Long id, QuotationStatus status) {
        Quotation q = get(id);
        q.setStatus(status);
        activity.record("STATUS", "Quotation", id, q.getNumber() + " -> " + status);
        return q;
    }

    @Transactional
    public Quotation duplicate(Long id) {
        Quotation src = get(id);
        Quotation q = new Quotation();
        q.setPublicToken(Tokens.random());
        q.setBuyerId(src.getBuyerId());
        q.setBuyerName(src.getBuyerName());
        q.setBuyerCompany(src.getBuyerCompany());
        q.setBuyerEmail(src.getBuyerEmail());
        q.setBuyerPhone(src.getBuyerPhone());
        q.setBuyerAddress(src.getBuyerAddress());
        q.setCurrency(src.getCurrency());
        q.setItems(src.getItems());
        q.setDiscountPct(src.getDiscountPct());
        q.setTaxPct(src.getTaxPct());
        q.setShipping(src.getShipping());
        q.setSubtotal(src.getSubtotal());
        q.setTotal(src.getTotal());
        q.setPriceTerms(src.getPriceTerms());
        q.setTerms(src.getTerms());
        q.setValidUntil(LocalDate.now().plusDays(15));
        repo.save(q);
        q.setNumber("QT-" + LocalDate.now().getYear() + "-" + String.format("%04d", q.getId()));
        activity.record("CREATE", "Quotation", q.getId(), "Copy of " + src.getNumber());
        return q;
    }

    @Transactional
    public void delete(Long id) {
        Quotation q = get(id);
        repo.delete(q);
        activity.record("DELETE", "Quotation", id, q.getNumber());
    }

    // ------------------------------------------------------------------ public link

    public Quotation byToken(String token) {
        return repo.findByPublicToken(token).orElseThrow(() -> ApiException.notFound("Quotation"));
    }

    /** Opening the link marks a draft as "sent" only when the team shares it, so nothing changes here. */
    @Transactional
    public Quotation accept(String token) {
        Quotation q = byToken(token);
        if (q.getStatus() == QuotationStatus.ACCEPTED) {
            return q;
        }
        if (q.getStatus() == QuotationStatus.DRAFT || q.getStatus() == QuotationStatus.REJECTED) {
            throw ApiException.badRequest("This quotation cannot be accepted online. Please contact us.");
        }
        if (q.getValidUntil() != null && q.getValidUntil().isBefore(LocalDate.now())) {
            throw ApiException.badRequest("This quotation has expired. Please ask us for an updated quotation.");
        }
        q.setStatus(QuotationStatus.ACCEPTED);
        q.setAcceptedAt(LocalDateTime.now());
        notifications.quotationAccepted(q);
        activity.record("ACCEPTED", "Quotation", q.getId(), q.getNumber() + " accepted by buyer online");
        return q;
    }

    public List<LineItem> items(Quotation q) {
        return Json.readList(q.getItems(), ITEMS);
    }

    // ------------------------------------------------------------------ helpers

    static List<LineItem> cleanItems(List<LineItem> in) {
        List<LineItem> out = new ArrayList<>();
        if (in == null) {
            return out;
        }
        for (LineItem i : in) {
            if (i == null || (Texts.clean(i.description()) == null && Texts.clean(i.code()) == null)) {
                continue;
            }
            if ((i.qty() != null && i.qty().signum() < 0) || (i.rate() != null && i.rate().signum() < 0)) {
                throw ApiException.badRequest("Quantity and rate cannot be negative");
            }
            out.add(new LineItem(Texts.clip(i.code(), 40), Texts.clip(i.description(), 300), i.qty(),
                    Texts.clip(i.unit(), 20), i.rate()));
        }
        if (out.isEmpty()) {
            throw ApiException.badRequest("Add at least one item with a description");
        }
        return out;
    }

    private static void totals(Quotation q, List<LineItem> items) {
        BigDecimal sub = items.stream().map(LineItem::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal afterDiscount = sub.subtract(sub.multiply(q.getDiscountPct()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
        BigDecimal tax = afterDiscount.multiply(q.getTaxPct()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        q.setSubtotal(sub.setScale(2, RoundingMode.HALF_UP));
        q.setTotal(afterDiscount.add(tax).add(q.getShipping()).setScale(2, RoundingMode.HALF_UP));
    }

    static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
