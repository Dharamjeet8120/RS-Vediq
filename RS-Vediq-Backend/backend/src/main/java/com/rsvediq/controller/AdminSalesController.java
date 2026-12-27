package com.rsvediq.controller;

import com.rsvediq.dto.Dtos.BuyerAdminRequest;
import com.rsvediq.dto.Dtos.OrderRequest;
import com.rsvediq.dto.Dtos.QuotationRequest;
import com.rsvediq.dto.Views.PageView;
import com.rsvediq.entity.Buyer;
import com.rsvediq.entity.BuyerStatus;
import com.rsvediq.entity.OrderStatus;
import com.rsvediq.entity.Quotation;
import com.rsvediq.entity.QuotationStatus;
import com.rsvediq.entity.SalesOrder;
import com.rsvediq.service.BuyerService;
import com.rsvediq.service.OrderService;
import com.rsvediq.service.QuotationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** Buyers (CRM), quotations and orders. */
@RestController
@RequestMapping("/api/admin")
public class AdminSalesController {

    private final BuyerService buyers;
    private final QuotationService quotations;
    private final OrderService orders;

    public AdminSalesController(BuyerService buyers, QuotationService quotations, OrderService orders) {
        this.buyers = buyers;
        this.quotations = quotations;
        this.orders = orders;
    }

    // ---------------- buyers ----------------

    @GetMapping("/buyers")
    public Map<String, Object> buyers(@RequestParam(required = false) BuyerStatus status, @RequestParam(required = false) String q,
                                      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("page", PageView.of(buyers.search(status, q, page, size), b -> b));
        m.put("counts", buyers.counts());
        return m;
    }

    @GetMapping("/buyers/{id}")
    public Map<String, Object> buyer(@PathVariable Long id) {
        return buyers.detail(id);
    }

    @PostMapping("/buyers")
    @ResponseStatus(HttpStatus.CREATED)
    public Buyer createBuyer(@Valid @RequestBody BuyerAdminRequest req) {
        return buyers.save(null, req);
    }

    @PutMapping("/buyers/{id}")
    public Buyer updateBuyer(@PathVariable Long id, @Valid @RequestBody BuyerAdminRequest req) {
        return buyers.save(id, req);
    }

    @DeleteMapping("/buyers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBuyer(@PathVariable Long id) {
        buyers.delete(id);
    }

    @GetMapping("/buyers/export")
    public ResponseEntity<byte[]> exportBuyers() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"buyers-" + LocalDate.now() + ".csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(buyers.exportCsv().getBytes(StandardCharsets.UTF_8));
    }

    // ---------------- quotations ----------------

    @GetMapping("/quotations")
    public PageView<Quotation> quotations(@RequestParam(required = false) QuotationStatus status, @RequestParam(required = false) String q,
                                          @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return PageView.of(quotations.search(status, q, page, size), x -> x);
    }

    @GetMapping("/quotations/{id}")
    public Quotation quotation(@PathVariable Long id) {
        return quotations.get(id);
    }

    @GetMapping("/quotations/draft")
    public Map<String, Object> draftQuotation(@RequestParam Long enquiryId) {
        return quotations.draftFromEnquiry(enquiryId);
    }

    @PostMapping("/quotations")
    @ResponseStatus(HttpStatus.CREATED)
    public Quotation createQuotation(@Valid @RequestBody QuotationRequest req) {
        return quotations.save(null, req);
    }

    @PutMapping("/quotations/{id}")
    public Quotation updateQuotation(@PathVariable Long id, @Valid @RequestBody QuotationRequest req) {
        return quotations.save(id, req);
    }

    @PutMapping("/quotations/{id}/status")
    public Quotation quotationStatus(@PathVariable Long id, @RequestParam QuotationStatus status) {
        return quotations.setStatus(id, status);
    }

    @PostMapping("/quotations/{id}/duplicate")
    @ResponseStatus(HttpStatus.CREATED)
    public Quotation duplicateQuotation(@PathVariable Long id) {
        return quotations.duplicate(id);
    }

    @DeleteMapping("/quotations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuotation(@PathVariable Long id) {
        quotations.delete(id);
    }

    // ---------------- orders ----------------

    @GetMapping("/orders")
    public Map<String, Object> orders(@RequestParam(required = false) OrderStatus status, @RequestParam(required = false) String q,
                                      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("page", PageView.of(orders.search(status, q, page, size), x -> x));
        m.put("counts", orders.counts());
        return m;
    }

    @GetMapping("/orders/{id}")
    public SalesOrder order(@PathVariable Long id) {
        return orders.get(id);
    }

    @GetMapping("/orders/draft")
    public Map<String, Object> draftOrder(@RequestParam Long quotationId) {
        return orders.draftFromQuotation(quotationId);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public SalesOrder createOrder(@Valid @RequestBody OrderRequest req) {
        return orders.save(null, req);
    }

    @PutMapping("/orders/{id}")
    public SalesOrder updateOrder(@PathVariable Long id, @Valid @RequestBody OrderRequest req) {
        return orders.save(id, req);
    }

    @DeleteMapping("/orders/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOrder(@PathVariable Long id) {
        orders.delete(id);
    }
}
