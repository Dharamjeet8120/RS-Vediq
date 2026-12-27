package com.rsvediq.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** A quote request sent from the website's contact form. */
@Entity
@Table(name = "enquiries", indexes = {
        @Index(name = "idx_enquiry_status", columnList = "status"),
        @Index(name = "idx_enquiry_follow_up", columnList = "follow_up_date"),
        @Index(name = "idx_enquiry_created", columnList = "created_at")
})
public class Enquiry extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 150)
    private String company;

    @Column(length = 150)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(length = 150)
    private String location;

    @Column(name = "inquiry_type", length = 60)
    private String inquiryType;

    @Column(length = 150)
    private String product;

    @Column(length = 60)
    private String quantity;

    @Column(length = 4000)
    private String message;

    /** QUOTE = price request, SAMPLE = sample request. */
    @Column(length = 10)
    private String kind = "QUOTE";

    /** Designs / products chosen in the website's enquiry list: JSON [{code, name, qty}] */
    @Column(columnDefinition = "TEXT")
    private String items;

    @Column(name = "buyer_id")
    private Long buyerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20)")
    private EnquiryStatus status = EnquiryStatus.NEW;

    @Column(name = "admin_notes", length = 4000)
    private String adminNotes;

    /** Date the team should contact the buyer again (shown on the dashboard). */
    @Column(name = "follow_up_date")
    private java.time.LocalDate followUpDate;

    @Column(name = "source_ip", length = 64)
    private String sourceIp;

    @Column(name = "user_agent", length = 300)
    private String userAgent;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getInquiryType() { return inquiryType; }
    public void setInquiryType(String inquiryType) { this.inquiryType = inquiryType; }
    public String getProduct() { return product; }
    public void setProduct(String product) { this.product = product; }
    public String getQuantity() { return quantity; }
    public void setQuantity(String quantity) { this.quantity = quantity; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getKind() { return kind == null ? "QUOTE" : kind; }
    public void setKind(String kind) { this.kind = kind; }
    public String getItems() { return items; }
    public void setItems(String items) { this.items = items; }
    public Long getBuyerId() { return buyerId; }
    public void setBuyerId(Long buyerId) { this.buyerId = buyerId; }
    public EnquiryStatus getStatus() { return status; }
    public void setStatus(EnquiryStatus status) { this.status = status; }
    public String getAdminNotes() { return adminNotes; }
    public void setAdminNotes(String adminNotes) { this.adminNotes = adminNotes; }
    public java.time.LocalDate getFollowUpDate() { return followUpDate; }
    public void setFollowUpDate(java.time.LocalDate followUpDate) { this.followUpDate = followUpDate; }
    public String getSourceIp() { return sourceIp; }
    public void setSourceIp(String sourceIp) { this.sourceIp = sourceIp; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
}
