package com.rsvediq.service;

import com.rsvediq.dto.Dtos.BuyerAdminRequest;
import com.rsvediq.dto.Dtos.BuyerLoginRequest;
import com.rsvediq.dto.Dtos.BuyerProfileRequest;
import com.rsvediq.dto.Dtos.BuyerRegisterRequest;
import com.rsvediq.dto.Views.BuyerLoginResponse;
import com.rsvediq.entity.Buyer;
import com.rsvediq.entity.BuyerStatus;
import com.rsvediq.entity.Enquiry;
import com.rsvediq.entity.Product;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.BuyerRepository;
import com.rsvediq.repository.EnquiryRepository;
import com.rsvediq.repository.ProductRepository;
import com.rsvediq.repository.QuotationRepository;
import com.rsvediq.repository.SalesOrderRepository;
import com.rsvediq.security.JwtService;
import com.rsvediq.security.LoginRateLimiter;
import com.rsvediq.util.Texts;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Buyer accounts: website registration / login (to see prices) and the CRM list in the admin panel. */
@Service
public class BuyerService {

    private final BuyerRepository repo;
    private final EnquiryRepository enquiries;
    private final QuotationRepository quotations;
    private final SalesOrderRepository orders;
    private final ProductRepository products;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final LoginRateLimiter limiter;
    private final NotificationService notifications;
    private final ActivityService activity;

    public BuyerService(BuyerRepository repo, EnquiryRepository enquiries, QuotationRepository quotations,
                        SalesOrderRepository orders, ProductRepository products, PasswordEncoder encoder, JwtService jwt,
                        LoginRateLimiter limiter, NotificationService notifications, ActivityService activity) {
        this.repo = repo;
        this.enquiries = enquiries;
        this.quotations = quotations;
        this.orders = orders;
        this.products = products;
        this.encoder = encoder;
        this.jwt = jwt;
        this.limiter = limiter;
        this.notifications = notifications;
        this.activity = activity;
    }

    // ------------------------------------------------------------------ website

    @Transactional
    public Map<String, Object> register(BuyerRegisterRequest req) {
        if (req.website() != null && !req.website().isBlank()) {
            return Map.of("ok", true, "status", "PENDING");
        }
        AdminUserService.checkStrength(req.password());
        String email = req.email().strip().toLowerCase();
        Buyer b = repo.findByEmailIgnoreCase(email).orElse(null);
        if (b != null && b.isHasLogin()) {
            throw ApiException.conflict("An account with this email already exists. Please log in.");
        }
        if (b == null) {
            b = new Buyer();
            b.setEmail(email);
        }
        b.setName(req.name().strip());
        b.setCompany(Texts.clip(req.company(), 150));
        b.setPhone(Texts.clip(req.phone(), 30));
        b.setLocation(Texts.clip(req.location(), 150));
        b.setPasswordHash(encoder.encode(req.password()));
        if (b.getStatus() != BuyerStatus.APPROVED) {
            b.setStatus(BuyerStatus.PENDING);
        }
        repo.save(b);
        notifications.newBuyer(b);
        return Map.of("ok", true, "status", b.getStatus().name());
    }

    @Transactional
    public BuyerLoginResponse login(BuyerLoginRequest req, String ip) {
        String email = req.email().strip().toLowerCase();
        limiter.check(ip, "buyer:" + email);
        Buyer b = repo.findByEmailIgnoreCase(email).orElse(null);
        if (b == null || !b.isHasLogin() || !encoder.matches(req.password(), b.getPasswordHash())) {
            limiter.failed(ip, "buyer:" + email);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password");
        }
        if (b.getStatus() == BuyerStatus.BLOCKED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account is not active. Please contact us.");
        }
        limiter.succeeded(ip, "buyer:" + email);
        b.setLastLoginAt(LocalDateTime.now());
        return new BuyerLoginResponse(jwt.issueBuyer(b), 30L * 24 * 3600, com.rsvediq.dto.Views.buyerSelf(b));
    }

    public Buyer me(Long id) {
        return find(id);
    }

    @Transactional
    public Buyer updateProfile(Long id, BuyerProfileRequest req) {
        Buyer b = find(id);
        b.setName(req.name().strip());
        b.setCompany(Texts.clip(req.company(), 150));
        b.setPhone(Texts.clip(req.phone(), 30));
        b.setLocation(Texts.clip(req.location(), 150));
        b.setGstNumber(Texts.clip(req.gstNumber(), 30));
        b.setAddress(Texts.clip(req.address(), 500));
        return b;
    }

    /** Wholesale prices: only for approved buyers. */
    @Transactional(readOnly = true)
    public Map<String, Object> prices(Long id) {
        Buyer b = find(id);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("approved", b.getStatus() == BuyerStatus.APPROVED);
        Map<String, Object> list = new LinkedHashMap<>();
        if (b.getStatus() == BuyerStatus.APPROVED) {
            for (Product p : products.findByActiveTrueOrderBySortOrderAscIdAsc()) {
                if (p.getPriceInr() == null && p.getPriceUsd() == null && p.getMoq() == null) {
                    continue;
                }
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("priceInr", p.getPriceInr());
                m.put("priceUsd", p.getPriceUsd());
                m.put("unit", Texts.orDefault(p.getPriceUnit(), "pair"));
                m.put("moq", p.getMoq());
                list.put(p.getSlug(), m);
            }
        }
        out.put("prices", list);
        return out;
    }

    /** The buyer's own quotations and orders (by email), for "My account" on the website. */
    public Map<String, Object> myDocuments(Long id) {
        Buyer b = find(id);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("quotations", quotations.findByBuyerEmailIgnoreCaseOrderByCreatedAtDesc(b.getEmail()).stream()
                .filter(q -> q.getStatus() != com.rsvediq.entity.QuotationStatus.DRAFT)
                .map(q -> Map.of("number", q.getNumber(), "date", q.getCreatedAt().toLocalDate().toString(),
                        "total", q.getTotal(), "currency", q.getCurrency(), "status", q.getStatus().name(),
                        "link", "/quote/" + q.getPublicToken())).toList());
        out.put("orders", orders.findByBuyerEmailIgnoreCaseOrderByCreatedAtDesc(b.getEmail()).stream()
                .map(o -> Map.of("number", o.getNumber(), "date", String.valueOf(o.getOrderDate()),
                        "status", o.getStatus().name(), "statusLabel", o.getStatus().getLabel(),
                        "link", "/track/" + o.getPublicToken())).toList());
        out.put("enquiries", enquiries.findByEmailIgnoreCaseOrderByCreatedAtDesc(b.getEmail()).stream().limit(20)
                .map(e -> Map.of("date", e.getCreatedAt().toLocalDate().toString(), "type", Texts.orDefault(e.getInquiryType(), "Enquiry"),
                        "reference", "ENQ-" + (1000 + e.getId()))).toList());
        return out;
    }

    /** Every website enquiry becomes (or updates) a buyer record in the CRM. */
    @Transactional
    public Long linkEnquiry(Enquiry e) {
        if (e.getEmail() == null) {
            return null;
        }
        Buyer b = repo.findByEmailIgnoreCase(e.getEmail()).orElse(null);
        if (b == null) {
            b = new Buyer();
            b.setEmail(e.getEmail().toLowerCase());
            b.setName(e.getName());
            b.setCompany(e.getCompany());
            b.setPhone(e.getPhone());
            b.setLocation(e.getLocation());
            b.setStatus(BuyerStatus.LEAD);
            repo.save(b);
        } else {
            if (b.getPhone() == null) {
                b.setPhone(e.getPhone());
            }
            if (b.getCompany() == null) {
                b.setCompany(e.getCompany());
            }
        }
        return b.getId();
    }

    // ------------------------------------------------------------------ admin CRM

    public Page<Buyer> search(BuyerStatus status, String q, int page, int size) {
        return repo.search(status, Texts.clean(q), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "updatedAt")));
    }

    public Map<String, Long> counts() {
        Map<String, Long> m = new LinkedHashMap<>();
        for (BuyerStatus s : BuyerStatus.values()) {
            m.put(s.name(), repo.countByStatus(s));
        }
        return m;
    }

    /** Buyer card with everything linked to the email: enquiries, quotations, orders. */
    public Map<String, Object> detail(Long id) {
        Buyer b = find(id);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("buyer", b);
        out.put("enquiries", enquiries.findByEmailIgnoreCaseOrderByCreatedAtDesc(b.getEmail()).stream()
                .map(e -> Map.of("id", e.getId(), "createdAt", e.getCreatedAt(), "type", Texts.orDefault(e.getInquiryType(), "-"),
                        "product", Texts.orDefault(e.getProduct(), "-"), "status", e.getStatus().name())).toList());
        out.put("quotations", quotations.findByBuyerEmailIgnoreCaseOrderByCreatedAtDesc(b.getEmail()).stream()
                .map(q -> Map.of("id", q.getId(), "number", String.valueOf(q.getNumber()), "createdAt", q.getCreatedAt(),
                        "total", q.getTotal(), "currency", q.getCurrency(), "status", q.getStatus().name())).toList());
        out.put("orders", orders.findByBuyerEmailIgnoreCaseOrderByCreatedAtDesc(b.getEmail()).stream()
                .map(o -> Map.of("id", o.getId(), "number", String.valueOf(o.getNumber()), "createdAt", o.getCreatedAt(),
                        "amount", o.getAmount(), "currency", o.getCurrency(), "status", o.getStatus().name())).toList());
        return out;
    }

    @Transactional
    public Buyer save(Long id, BuyerAdminRequest req) {
        String email = req.email().strip().toLowerCase();
        Buyer b = id == null ? new Buyer() : find(id);
        repo.findByEmailIgnoreCase(email).filter(o -> !o.getId().equals(b.getId())).ifPresent(o -> {
            throw ApiException.conflict("Another buyer already uses this email");
        });
        BuyerStatus before = b.getStatus();
        b.setName(req.name().strip());
        b.setEmail(email);
        b.setCompany(Texts.clip(req.company(), 150));
        b.setPhone(Texts.clip(req.phone(), 30));
        b.setLocation(Texts.clip(req.location(), 150));
        b.setGstNumber(Texts.clip(req.gstNumber(), 30));
        b.setAddress(Texts.clip(req.address(), 500));
        b.setTags(Texts.clip(req.tags(), 200));
        b.setNotes(Texts.clip(req.notes(), 4000));
        if (req.status() != null) {
            b.setStatus(req.status());
        } else if (id == null) {
            b.setStatus(BuyerStatus.LEAD);
        }
        if (req.password() != null && !req.password().isBlank()) {
            AdminUserService.checkStrength(req.password());
            b.setPasswordHash(encoder.encode(req.password()));
            b.setTokenVersion(b.getTokenVersion() + 1);
        }
        if (b.getStatus() == BuyerStatus.BLOCKED && before != BuyerStatus.BLOCKED) {
            b.setTokenVersion(b.getTokenVersion() + 1);
        }
        repo.save(b);
        if (before == BuyerStatus.PENDING && b.getStatus() == BuyerStatus.APPROVED) {
            notifications.buyerApproved(b);
        }
        activity.record(id == null ? "CREATE" : "UPDATE", "Buyer", b.getId(), b.getEmail() + " (" + b.getStatus() + ")");
        return b;
    }

    @Transactional
    public void delete(Long id) {
        Buyer b = find(id);
        repo.delete(b);
        activity.record("DELETE", "Buyer", id, b.getEmail());
    }

    /** Excel-friendly CSV of all buyers. */
    public String exportCsv() {
        StringBuilder sb = new StringBuilder("﻿Name,Company,Email,Phone,Location,GST,Status,Tags,Created\n");
        for (Buyer b : repo.findAll(Sort.by("name"))) {
            sb.append(String.join(",", List.of(csv(b.getName()), csv(b.getCompany()), csv(b.getEmail()), csv(b.getPhone()),
                    csv(b.getLocation()), csv(b.getGstNumber()), csv(b.getStatus().name()), csv(b.getTags()),
                    csv(b.getCreatedAt() == null ? "" : b.getCreatedAt().toLocalDate().toString())))).append('\n');
        }
        return sb.toString();
    }

    private static String csv(String v) {
        if (v == null) {
            return "\"\"";
        }
        String s = !v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0 ? "'" + v : v;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private Buyer find(Long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Buyer"));
    }
}
