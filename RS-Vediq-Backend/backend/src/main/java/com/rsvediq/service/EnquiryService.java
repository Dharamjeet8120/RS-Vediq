package com.rsvediq.service;

import com.rsvediq.dto.Dtos.EnquiryRequest;
import com.rsvediq.dto.Dtos.EnquiryUpdateRequest;
import com.rsvediq.entity.Enquiry;
import com.rsvediq.entity.EnquiryStatus;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.EnquiryRepository;
import com.rsvediq.util.Texts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class EnquiryService {

    /** Statuses that still need work (follow-ups only matter for these). */
    public static final List<EnquiryStatus> OPEN = List.of(EnquiryStatus.NEW, EnquiryStatus.CONTACTED, EnquiryStatus.QUOTED);

    private static final DateTimeFormatter CSV_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final EnquiryRepository repo;
    private final NotificationService notifications;
    private final ActivityService activity;
    private final BuyerService buyers;
    private final int maxPerWindow;
    private final int windowMinutes;

    public EnquiryService(EnquiryRepository repo, NotificationService notifications, ActivityService activity,
                          @org.springframework.context.annotation.Lazy BuyerService buyers,
                          @Value("${app.enquiry.max-per-window:5}") int maxPerWindow,
                          @Value("${app.enquiry.window-minutes:10}") int windowMinutes) {
        this.repo = repo;
        this.notifications = notifications;
        this.activity = activity;
        this.buyers = buyers;
        this.maxPerWindow = maxPerWindow;
        this.windowMinutes = windowMinutes;
    }

    /** Saves a quote request from the website. Bots that fill the hidden field get a fake "ok". */
    @Transactional
    public Enquiry submit(EnquiryRequest req, String ip, String userAgent) {
        boolean bot = req.website() != null && !req.website().isBlank();
        if (repo.countBySourceIpAndCreatedAtAfter(ip, LocalDateTime.now().minusMinutes(windowMinutes)) >= maxPerWindow) {
            throw ApiException.tooMany("You have sent several enquiries just now. Please wait a few minutes, "
                    + "or contact us on WhatsApp.");
        }
        if (Texts.clean(req.email()) == null && Texts.clean(req.phone()) == null && Texts.clean(req.message()) == null) {
            throw ApiException.badRequest("Please add your email, phone or a short message so we can reply");
        }
        Enquiry e = new Enquiry();
        e.setName(Texts.clip(req.name(), 120));
        e.setCompany(Texts.clip(req.company(), 150));
        e.setEmail(Texts.clip(req.email(), 150));
        e.setPhone(Texts.clip(req.phone(), 30));
        e.setLocation(Texts.clip(req.location(), 150));
        e.setInquiryType(Texts.clip(req.inquiryType(), 60));
        e.setProduct(Texts.clip(req.product(), 150));
        e.setQuantity(Texts.clip(req.quantity(), 60));
        e.setMessage(Texts.clip(req.message(), 4000));
        e.setSourceIp(Texts.clip(ip, 64));
        e.setUserAgent(Texts.clip(userAgent, 300));
        e.setKind("SAMPLE".equalsIgnoreCase(req.kind()) ? "SAMPLE" : "QUOTE");
        if (req.items() != null && !req.items().isEmpty()) {
            List<com.rsvediq.dto.CartItem> items = req.items().stream().filter(java.util.Objects::nonNull).limit(100)
                    .map(i -> new com.rsvediq.dto.CartItem(Texts.clip(i.code(), 40), Texts.clip(i.name(), 150),
                            i.qty() == null ? null : Math.max(0, Math.min(i.qty(), 10_000_000))))
                    .filter(i -> i.code() != null || i.name() != null).toList();
            e.setItems(items.isEmpty() ? null : com.rsvediq.util.Json.write(items));
        }
        e.setStatus(bot ? EnquiryStatus.SPAM : EnquiryStatus.NEW);
        repo.save(e);
        if (!bot) {
            e.setBuyerId(buyers.linkEnquiry(e));
        }
        if (!bot) {
            notifications.newEnquiry(e);
            notifications.acknowledge(e);
        }
        return e;
    }

    public Page<Enquiry> search(EnquiryStatus status, String kind, String q, int page, int size) {
        return repo.search(status, Texts.clean(kind), Texts.clean(q),
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    /** Enquiries to call back today (or overdue), oldest date first. */
    public Page<Enquiry> followUpsDue(int page, int size) {
        return repo.findByFollowUpDateLessThanEqualAndStatusIn(LocalDate.now(), OPEN,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("followUpDate", "createdAt")));
    }

    public long followUpsDueCount() {
        return repo.countByFollowUpDateLessThanEqualAndStatusIn(LocalDate.now(), OPEN);
    }

    public Enquiry get(Long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Enquiry"));
    }

    @Transactional
    public Enquiry update(Long id, EnquiryUpdateRequest req) {
        Enquiry e = get(id);
        if (req.status() != null && req.status() != e.getStatus()) {
            activity.record("STATUS", "Enquiry", id, e.getName() + ": " + e.getStatus() + " -> " + req.status());
            e.setStatus(req.status());
        }
        if (req.adminNotes() != null) {
            e.setAdminNotes(Texts.clip(req.adminNotes(), 4000));
        }
        if (req.followUpDate() != null) {
            if (req.followUpDate().isBlank()) {
                e.setFollowUpDate(null);
            } else {
                try {
                    e.setFollowUpDate(LocalDate.parse(req.followUpDate().strip()));
                } catch (DateTimeParseException ex) {
                    throw ApiException.badRequest("Follow-up date is not valid");
                }
            }
        }
        return e;
    }

    @Transactional
    public void setStatus(List<Long> ids, EnquiryStatus status) {
        repo.findAllById(ids).forEach(e -> e.setStatus(status));
        activity.record("STATUS", "Enquiry", null, ids.size() + " enquiries -> " + status);
    }

    @Transactional
    public void delete(List<Long> ids) {
        List<Enquiry> list = repo.findAllById(ids);
        repo.deleteAll(list);
        activity.record("DELETE", "Enquiry", null, list.size() + " enquiries");
    }

    /** Excel-friendly CSV (UTF-8 with BOM) of the filtered enquiries. */
    public String exportCsv(EnquiryStatus status, String q) {
        List<Enquiry> list = repo.search(status, null, Texts.clean(q),
                PageRequest.of(0, 10000, Sort.by(Sort.Direction.DESC, "createdAt"))).getContent();
        StringBuilder sb = new StringBuilder("﻿");
        sb.append("Date,Name,Company,Email,Phone,Location,Type,Product,Quantity,Designs,Message,Status,Follow-up,Notes\n");
        for (Enquiry e : list) {
            sb.append(csv(e.getCreatedAt() == null ? "" : e.getCreatedAt().format(CSV_DATE))).append(',')
                    .append(csv(e.getName())).append(',').append(csv(e.getCompany())).append(',')
                    .append(csv(e.getEmail())).append(',').append(csv(e.getPhone())).append(',')
                    .append(csv(e.getLocation())).append(',').append(csv(e.getInquiryType())).append(',')
                    .append(csv(e.getProduct())).append(',').append(csv(e.getQuantity())).append(',')
                    .append(csv(itemsText(e))).append(',')
                    .append(csv(e.getMessage())).append(',').append(csv(e.getStatus().name())).append(',')
                    .append(csv(e.getFollowUpDate() == null ? "" : e.getFollowUpDate().toString())).append(',')
                    .append(csv(e.getAdminNotes())).append('\n');
        }
        activity.record("EXPORT", "Enquiry", null, list.size() + " rows");
        return sb.toString();
    }

    private static String itemsText(Enquiry e) {
        return com.rsvediq.util.Json.readList(e.getItems(), new com.fasterxml.jackson.core.type.TypeReference<List<com.rsvediq.dto.CartItem>>() { })
                .stream().map(i -> (i.code() != null ? i.code() : i.name()) + (i.qty() != null ? " x" + i.qty() : ""))
                .collect(java.util.stream.Collectors.joining("; "));
    }

    /** Quotes a CSV cell and stops spreadsheet formula injection (=, +, -, @). */
    private static String csv(String v) {
        if (v == null) {
            return "";
        }
        String s = v;
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
