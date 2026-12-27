package com.rsvediq.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** One sock design in the catalogue, quoted by its code (e.g. RSV-105) in enquiries. */
@Entity
@Table(name = "designs")
public class Design extends BaseEntity {

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private DesignGroup designGroup;

    @Column(name = "image_url", nullable = false, length = 500)
    private String imageUrl;

    @Column(length = 150)
    private String title;

    @Column(length = 200)
    private String colours;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean active = true;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public DesignGroup getGroup() { return designGroup; }
    public void setGroup(DesignGroup group) { this.designGroup = group; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getColours() { return colours; }
    public void setColours(String colours) { this.colours = colours; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
