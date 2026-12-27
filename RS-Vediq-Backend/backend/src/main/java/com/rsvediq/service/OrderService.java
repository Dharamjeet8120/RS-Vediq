package com.rsvediq.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.rsvediq.dto.Dtos.OrderRequest;
import com.rsvediq.dto.HistoryEntry;
import com.rsvediq.dto.LineItem;
import com.rsvediq.entity.OrderStatus;
import com.rsvediq.entity.Quotation;
import com.rsvediq.entity.QuotationStatus;
import com.rsvediq.entity.SalesOrder;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.BuyerRepository;
import com.rsvediq.repository.QuotationRepository;
import com.rsvediq.repository.SalesOrderRepository;
import com.rsvediq.util.Json;
import com.rsvediq.util.Texts;
import com.rsvediq.util.Tokens;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Orders from confirmation to delivery, with a tracking link for the buyer. */
@Service
public class OrderService {

    static final TypeReference<List<HistoryEntry>> HISTORY = new TypeReference<>() { };

    private final SalesOrderRepository repo;
    private final QuotationRepository quotations;
    private final QuotationService quotationService;
    private final BuyerRepository buyers;
    private final ActivityService activity;

    public OrderService(SalesOrderRepository repo, QuotationRepository quotations, QuotationService quotationService,
                        BuyerRepository buyers, ActivityService activity) {
        this.repo = repo;
        this.quotations = quotations;
        this.quotationService = quotationService;
        this.buyers = buyers;
        this.activity = activity;
    }

    public Page<SalesOrder> search(OrderStatus status, String q, int page, int size) {
        return repo.search(status, Texts.clean(q), PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    public Map<String, Long> counts() {
        Map<String, Long> m = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) {
            m.put(s.name(), repo.countByStatus(s));
        }
        return m;
    }

    public long activeCount() {
        return repo.countByStatusIn(List.of(OrderStatus.SAMPLE, OrderStatus.CONFIRMED, OrderStatus.IN_PRODUCTION,
                OrderStatus.QUALITY_CHECK, OrderStatus.PACKED, OrderStatus.DISPATCHED));
    }

    public SalesOrder get(Long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Order"));
    }

    /** Pre-filled order from an accepted quotation. */
    public Map<String, Object> draftFromQuotation(Long quotationId) {
        Quotation q = quotations.findById(quotationId).orElseThrow(() -> ApiException.notFound("Quotation"));
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("quotationId", q.getId());
        d.put("buyerId", q.getBuyerId());
        d.put("buyerName", q.getBuyerName());
        d.put("buyerCompany", q.getBuyerCompany());
        d.put("buyerEmail", q.getBuyerEmail());
        d.put("buyerPhone", q.getBuyerPhone());
        d.put("shipTo", q.getBuyerAddress());
        d.put("items", quotationService.items(q));
        d.put("currency", q.getCurrency());
        d.put("amount", q.getTotal());
        d.put("orderDate", LocalDate.now().toString());
        d.put("expectedDispatch", LocalDate.now().plusDays(21).toString());
        return d;
    }

    @Transactional
    public SalesOrder save(Long id, OrderRequest req) {
        SalesOrder o = id == null ? new SalesOrder() : get(id);
        OrderStatus before = id == null ? null : o.getStatus();
        if (id == null) {
            o.setPublicToken(Tokens.random());
        }
        o.setQuotationId(req.quotationId());
        o.setBuyerName(req.buyerName().strip());
        o.setBuyerCompany(Texts.clip(req.buyerCompany(), 150));
        o.setBuyerEmail(Texts.clip(req.buyerEmail(), 150));
        o.setBuyerPhone(Texts.clip(req.buyerPhone(), 30));
        o.setShipTo(Texts.clip(req.shipTo(), 500));
        Long buyerId = req.buyerId();
        if (buyerId == null && o.getBuyerEmail() != null) {
            buyerId = buyers.findByEmailIgnoreCase(o.getBuyerEmail()).map(b -> b.getId()).orElse(null);
        }
        o.setBuyerId(buyerId);
        List<LineItem> items = req.items() == null || req.items().isEmpty() ? new ArrayList<>() : QuotationService.cleanItems(req.items());
        o.setItems(Json.write(items));
        o.setCurrency(Texts.orDefault(req.currency(), "INR").toUpperCase());
        BigDecimal amount = req.amount();
        if (amount == null) {
            amount = items.stream().map(LineItem::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        o.setAmount(amount);
        o.setAmountPaid(QuotationService.nz(req.amountPaid()));
        o.setStatus(req.status() == null ? OrderStatus.CONFIRMED : req.status());
        o.setOrderDate(req.orderDate() == null ? LocalDate.now() : req.orderDate());
        o.setExpectedDispatch(req.expectedDispatch());
        o.setDispatchedOn(req.dispatchedOn());
        if (o.getStatus() == OrderStatus.DISPATCHED && o.getDispatchedOn() == null) {
            o.setDispatchedOn(LocalDate.now());
        }
        o.setTransporter(Texts.clip(req.transporter(), 120));
        o.setTrackingNumber(Texts.clip(req.trackingNumber(), 80));
        String url = Texts.clip(req.trackingUrl(), 300);
        if (url != null && !url.matches("https?://\\S+")) {
            throw ApiException.badRequest("Tracking link must start with https://");
        }
        o.setTrackingUrl(url);
        o.setBuyerNote(Texts.clip(req.buyerNote(), 1000));
        o.setNotes(Texts.clip(req.notes(), 4000));
        if (before != o.getStatus()) {
            List<HistoryEntry> h = history(o);
            h.add(new HistoryEntry(o.getStatus().name(), o.getStatus().getLabel(), LocalDateTime.now(), Texts.clip(req.statusNote(), 300)));
            o.setHistory(Json.write(h));
        }
        repo.save(o);
        if (o.getNumber() == null) {
            o.setNumber("SO-" + LocalDate.now().getYear() + "-" + String.format("%04d", o.getId()));
        }
        if (o.getQuotationId() != null && id == null) {
            quotations.findById(o.getQuotationId()).ifPresent(q -> q.setStatus(QuotationStatus.ACCEPTED));
        }
        activity.record(id == null ? "CREATE" : "UPDATE", "Order", o.getId(),
                o.getNumber() + " · " + o.getBuyerName() + (before != o.getStatus() ? " -> " + o.getStatus().getLabel() : ""));
        return o;
    }

    @Transactional
    public void delete(Long id) {
        SalesOrder o = get(id);
        repo.delete(o);
        activity.record("DELETE", "Order", id, o.getNumber());
    }

    public SalesOrder byToken(String token) {
        return repo.findByPublicToken(token).orElseThrow(() -> ApiException.notFound("Order"));
    }

    public List<HistoryEntry> history(SalesOrder o) {
        return Json.readList(o.getHistory(), HISTORY);
    }

    public List<LineItem> items(SalesOrder o) {
        return Json.readList(o.getItems(), QuotationService.ITEMS);
    }
}
