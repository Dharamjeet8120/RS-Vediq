package com.rsvediq.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A confirmed order, tracked from sample to delivery. The buyer can follow it with a tracking link. */
@Entity
@Table(name = "sales_orders", indexes = {
        @Index(name = "idx_order_status", columnList = "status"),
        @Index(name = "idx_order_email", columnList = "buyer_email")
})
public class SalesOrder extends BaseEntity {

    @Column(unique = true, length = 30)
    private String number;

    @Column(name = "buyer_id")
    private Long buyerId;

    @Column(name = "quotation_id")
    private Long quotationId;

    @Column(name = "buyer_name", nullable = false, length = 120)
    private String buyerName;

    @Column(name = "buyer_company", length = 150)
    private String buyerCompany;

    @Column(name = "buyer_email", length = 150)
    private String buyerEmail;

    @Column(name = "buyer_phone", length = 30)
    private String buyerPhone;

    @Column(name = "ship_to", length = 500)
    private String shipTo;

    /** JSON list of line items: [{code, description, qty, unit, rate}] */
    @Column(columnDefinition = "TEXT")
    private String items;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(precision = 14, scale = 2)
    private BigDecimal amount = BigDecimal.ZERO;

    @Column(name = "amount_paid", precision = 14, scale = 2)
    private BigDecimal amountPaid = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private OrderStatus status = OrderStatus.CONFIRMED;

    @Column(name = "order_date")
    private LocalDate orderDate;

    @Column(name = "expected_dispatch")
    private LocalDate expectedDispatch;

    @Column(name = "dispatched_on")
    private LocalDate dispatchedOn;

    @Column(length = 120)
    private String transporter;

    @Column(name = "tracking_number", length = 80)
    private String trackingNumber;

    @Column(name = "tracking_url", length = 300)
    private String trackingUrl;

    /** Shown to the buyer on the tracking page. */
    @Column(name = "buyer_note", length = 1000)
    private String buyerNote;

    /** Internal only. */
    @Column(length = 4000)
    private String notes;

    /** JSON list of status changes: [{status, date, note}] */
    @Column(columnDefinition = "TEXT")
    private String history;

    @Column(name = "public_token", nullable = false, unique = true, length = 40)
    private String publicToken;

    public String getNumber() { return number; }
    public void setNumber(String number) { this.number = number; }
    public Long getBuyerId() { return buyerId; }
    public void setBuyerId(Long buyerId) { this.buyerId = buyerId; }
    public Long getQuotationId() { return quotationId; }
    public void setQuotationId(Long quotationId) { this.quotationId = quotationId; }
    public String getBuyerName() { return buyerName; }
    public void setBuyerName(String buyerName) { this.buyerName = buyerName; }
    public String getBuyerCompany() { return buyerCompany; }
    public void setBuyerCompany(String buyerCompany) { this.buyerCompany = buyerCompany; }
    public String getBuyerEmail() { return buyerEmail; }
    public void setBuyerEmail(String buyerEmail) { this.buyerEmail = buyerEmail; }
    public String getBuyerPhone() { return buyerPhone; }
    public void setBuyerPhone(String buyerPhone) { this.buyerPhone = buyerPhone; }
    public String getShipTo() { return shipTo; }
    public void setShipTo(String shipTo) { this.shipTo = shipTo; }
    public String getItems() { return items; }
    public void setItems(String items) { this.items = items; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public void setAmountPaid(BigDecimal amountPaid) { this.amountPaid = amountPaid; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate orderDate) { this.orderDate = orderDate; }
    public LocalDate getExpectedDispatch() { return expectedDispatch; }
    public void setExpectedDispatch(LocalDate expectedDispatch) { this.expectedDispatch = expectedDispatch; }
    public LocalDate getDispatchedOn() { return dispatchedOn; }
    public void setDispatchedOn(LocalDate dispatchedOn) { this.dispatchedOn = dispatchedOn; }
    public String getTransporter() { return transporter; }
    public void setTransporter(String transporter) { this.transporter = transporter; }
    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }
    public String getTrackingUrl() { return trackingUrl; }
    public void setTrackingUrl(String trackingUrl) { this.trackingUrl = trackingUrl; }
    public String getBuyerNote() { return buyerNote; }
    public void setBuyerNote(String buyerNote) { this.buyerNote = buyerNote; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getHistory() { return history; }
    public void setHistory(String history) { this.history = history; }
    public String getPublicToken() { return publicToken; }
    public void setPublicToken(String publicToken) { this.publicToken = publicToken; }
}
