package com.rsvediq.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "products")
public class Product extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 140)
    private String slug;

    @Column(length = 1000)
    private String description;

    @Column(length = 200)
    private String material;

    @Column(length = 200)
    private String sizes;

    @Column(length = 200)
    private String packing;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    /** true = show the whole picture (wide banner-style photos); false = crop to fill the card. */
    @Column(name = "image_fit", nullable = false)
    private boolean imageFit;

    /** Shown in the "Our range" block on the home page. */
    @Column(nullable = false)
    private boolean featured;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean active = true;

    /** Wholesale prices, shown only to approved buyers who log in on the website. */
    @Column(name = "price_inr", precision = 12, scale = 2)
    private java.math.BigDecimal priceInr;

    @Column(name = "price_usd", precision = 12, scale = 2)
    private java.math.BigDecimal priceUsd;

    @Column(name = "price_unit", length = 30)
    private String priceUnit;

    @Column(length = 100)
    private String moq;

    @Column(name = "name_hi", length = 160)
    private String nameHi;

    @Column(name = "description_hi", length = 1500)
    private String descriptionHi;

    /** Extra photos shown in the product detail window on the website. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "product_images", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @Column(name = "image_url", length = 500)
    private List<String> gallery = new ArrayList<>();

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "product_categories",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id"))
    @OrderBy("sortOrder ASC")
    private Set<Category> categories = new LinkedHashSet<>();

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getMaterial() { return material; }
    public void setMaterial(String material) { this.material = material; }
    public String getSizes() { return sizes; }
    public void setSizes(String sizes) { this.sizes = sizes; }
    public String getPacking() { return packing; }
    public void setPacking(String packing) { this.packing = packing; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public boolean isImageFit() { return imageFit; }
    public void setImageFit(boolean imageFit) { this.imageFit = imageFit; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public java.math.BigDecimal getPriceInr() { return priceInr; }
    public void setPriceInr(java.math.BigDecimal priceInr) { this.priceInr = priceInr; }
    public java.math.BigDecimal getPriceUsd() { return priceUsd; }
    public void setPriceUsd(java.math.BigDecimal priceUsd) { this.priceUsd = priceUsd; }
    public String getPriceUnit() { return priceUnit; }
    public void setPriceUnit(String priceUnit) { this.priceUnit = priceUnit; }
    public String getMoq() { return moq; }
    public void setMoq(String moq) { this.moq = moq; }
    public String getNameHi() { return nameHi; }
    public void setNameHi(String nameHi) { this.nameHi = nameHi; }
    public String getDescriptionHi() { return descriptionHi; }
    public void setDescriptionHi(String descriptionHi) { this.descriptionHi = descriptionHi; }
    public List<String> getGallery() { return gallery; }
    public void setGallery(List<String> gallery) { this.gallery = gallery; }
    public Set<Category> getCategories() { return categories; }
    public void setCategories(Set<Category> categories) { this.categories = categories; }
}
