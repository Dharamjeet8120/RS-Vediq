package com.rsvediq.service;

import com.rsvediq.entity.Enquiry;
import com.rsvediq.entity.EnquiryStatus;
import com.rsvediq.repository.DesignRepository;
import com.rsvediq.repository.EnquiryRepository;
import com.rsvediq.repository.MediaRepository;
import com.rsvediq.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Numbers for the admin home page. */
@Service
public class DashboardService {

    private final EnquiryRepository enquiries;
    private final ProductRepository products;
    private final DesignRepository designs;
    private final MediaRepository media;
    private final AnalyticsService analytics;
    private final EnquiryService enquiryService;
    private final com.rsvediq.repository.BuyerRepository buyers;
    private final com.rsvediq.repository.QuotationRepository quotations;
    private final OrderService orders;

    public DashboardService(EnquiryRepository enquiries, ProductRepository products, DesignRepository designs,
                            MediaRepository media, AnalyticsService analytics, EnquiryService enquiryService,
                            com.rsvediq.repository.BuyerRepository buyers, com.rsvediq.repository.QuotationRepository quotations,
                            OrderService orders) {
        this.buyers = buyers;
        this.quotations = quotations;
        this.orders = orders;
        this.enquiries = enquiries;
        this.products = products;
        this.designs = designs;
        this.media = media;
        this.analytics = analytics;
        this.enquiryService = enquiryService;
    }

    public Map<String, Object> summary() {
        Map<String, Object> m = new LinkedHashMap<>();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (EnquiryStatus s : EnquiryStatus.values()) {
            byStatus.put(s.name(), enquiries.countByStatus(s));
        }
        m.put("enquiriesByStatus", byStatus);
        m.put("enquiriesTotal", enquiries.count());
        m.put("enquiriesLast7Days", enquiries.countByCreatedAtAfter(LocalDateTime.now().minusDays(7)));
        m.put("productsActive", products.countByActiveTrue());
        m.put("productsTotal", products.count());
        m.put("designsActive", designs.countByActiveTrue());
        m.put("designsTotal", designs.count());
        m.put("mediaCount", media.count());
        m.put("mediaBytes", media.totalBytes());

        // enquiries per day for the last 30 days (zero-filled)
        LocalDate start = LocalDate.now().minusDays(29);
        List<Enquiry> recent = enquiries.findByCreatedAtAfter(start.atStartOfDay());
        Map<LocalDate, Long> counts = recent.stream()
                .filter(e -> e.getStatus() != EnquiryStatus.SPAM)
                .collect(Collectors.groupingBy(e -> e.getCreatedAt().toLocalDate(), TreeMap::new, Collectors.counting()));
        List<Map<String, Object>> daily = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            LocalDate d = start.plusDays(i);
            daily.add(Map.of("date", d.toString(), "count", counts.getOrDefault(d, 0L)));
        }
        m.put("daily", daily);

        // top requested products / types in the last 30 days
        m.put("topProducts", top(recent, Enquiry::getProduct));
        m.put("byType", top(recent, Enquiry::getInquiryType));

        // website visits and conversion (enquiries per 100 visits, last 30 days)
        Map<String, Object> visits = analytics.summary();
        m.putAll(visits);
        long views30 = (long) visits.get("views30Days");
        long enq30 = daily.stream().mapToLong(x -> (long) x.get("count")).sum();
        m.put("conversionRate", views30 == 0 ? 0.0 : Math.round(enq30 * 1000.0 / views30) / 10.0);

        // sales: buyers waiting for approval, open quotations, running orders, sample requests
        m.put("buyersPending", buyers.countByStatus(com.rsvediq.entity.BuyerStatus.PENDING));
        m.put("buyersTotal", buyers.count());
        m.put("quotationsSent", quotations.countByStatus(com.rsvediq.entity.QuotationStatus.SENT));
        m.put("quotationsAccepted", quotations.countByStatus(com.rsvediq.entity.QuotationStatus.ACCEPTED));
        m.put("ordersActive", orders.activeCount());
        m.put("samplesRequested", enquiries.countByKind("SAMPLE"));

        // follow-ups due today or overdue
        m.put("followUpsDue", enquiryService.followUpsDueCount());
        m.put("followUps", enquiryService.followUpsDue(0, 5).getContent().stream().map(e -> {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", e.getId());
            r.put("name", e.getName());
            r.put("company", e.getCompany());
            r.put("status", e.getStatus());
            r.put("followUpDate", e.getFollowUpDate());
            return r;
        }).toList());

        m.put("latest", enquiries.findTop5ByOrderByCreatedAtDesc().stream().map(e -> {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", e.getId());
            r.put("name", e.getName());
            r.put("company", e.getCompany());
            r.put("inquiryType", e.getInquiryType());
            r.put("status", e.getStatus());
            r.put("createdAt", e.getCreatedAt());
            return r;
        }).toList());
        return m;
    }

    private static List<Map<String, Object>> top(List<Enquiry> list, Function<Enquiry, String> field) {
        return list.stream()
                .filter(e -> e.getStatus() != EnquiryStatus.SPAM)
                .map(field).filter(Objects::nonNull).filter(s -> !s.isBlank())
                .collect(Collectors.groupingBy(s -> s, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(6)
                .map(e -> Map.<String, Object>of("label", e.getKey(), "count", e.getValue()))
                .toList();
    }
}
