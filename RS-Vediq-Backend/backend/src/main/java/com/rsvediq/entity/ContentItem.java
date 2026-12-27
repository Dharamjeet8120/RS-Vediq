package com.rsvediq.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * One item in a repeating website block, e.g. a "Why buyers work with us" card,
 * an order step, a wholesale term or an export market. The section key says
 * which block it belongs to (see {@link ContentSection}).
 */
@Entity
@Table(name = "content_items", indexes = @Index(name = "idx_content_section", columnList = "section,sort_order"))
public class ContentItem extends BaseEntity {

    @Column(nullable = false, length = 40)
    private String section;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String body;

    @Column(name = "title_hi", length = 300)
    private String titleHi;

    @Column(name = "body_hi", length = 3000)
    private String bodyHi;

    @Column(length = 40)
    private String icon;

    @Column(name = "link_label", length = 80)
    private String linkLabel;

    @Column(name = "link_url", length = 300)
    private String linkUrl;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean active = true;

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getTitleHi() { return titleHi; }
    public void setTitleHi(String titleHi) { this.titleHi = titleHi; }
    public String getBodyHi() { return bodyHi; }
    public void setBodyHi(String bodyHi) { this.bodyHi = bodyHi; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public String getLinkLabel() { return linkLabel; }
    public void setLinkLabel(String linkLabel) { this.linkLabel = linkLabel; }
    public String getLinkUrl() { return linkUrl; }
    public void setLinkUrl(String linkUrl) { this.linkUrl = linkUrl; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
