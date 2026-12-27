package com.rsvediq.service;

import com.rsvediq.dto.Dtos.ProductRequest;
import com.rsvediq.dto.Views.ProductView;
import com.rsvediq.entity.Category;
import com.rsvediq.entity.Product;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.CategoryRepository;
import com.rsvediq.repository.ProductRepository;
import com.rsvediq.util.Texts;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProductService {

    private final ProductRepository repo;
    private final CategoryRepository categories;
    private final ActivityService activity;

    public ProductService(ProductRepository repo, CategoryRepository categories, ActivityService activity) {
        this.repo = repo;
        this.categories = categories;
        this.activity = activity;
    }

    @Transactional(readOnly = true)
    public List<ProductView> list() {
        return repo.findAllByOrderBySortOrderAscIdAsc().stream().map(ProductView::of).toList();
    }

    @Transactional(readOnly = true)
    public ProductView get(Long id) {
        return ProductView.of(find(id));
    }

    @Transactional
    public ProductView create(ProductRequest req) {
        Product p = new Product();
        apply(p, req, null);
        if (req.sortOrder() == null) {
            p.setSortOrder((int) repo.count() + 1);
        }
        repo.save(p);
        activity.record("CREATE", "Product", p.getId(), p.getName());
        return ProductView.of(p);
    }

    @Transactional
    public ProductView update(Long id, ProductRequest req) {
        Product p = find(id);
        apply(p, req, id);
        activity.record("UPDATE", "Product", id, p.getName());
        return ProductView.of(p);
    }

    @Transactional
    public ProductView duplicate(Long id) {
        Product src = find(id);
        Product p = new Product();
        p.setName(src.getName() + " (copy)");
        p.setSlug(uniqueSlug(Texts.slugify(p.getName()), null));
        p.setDescription(src.getDescription());
        p.setMaterial(src.getMaterial());
        p.setSizes(src.getSizes());
        p.setPacking(src.getPacking());
        p.setImageUrl(src.getImageUrl());
        p.setImageFit(src.isImageFit());
        p.setFeatured(false);
        p.setActive(false);
        p.setSortOrder((int) repo.count() + 1);
        p.setCategories(new LinkedHashSet<>(src.getCategories()));
        p.setGallery(new java.util.ArrayList<>(src.getGallery()));
        p.setPriceInr(src.getPriceInr());
        p.setPriceUsd(src.getPriceUsd());
        p.setPriceUnit(src.getPriceUnit());
        p.setMoq(src.getMoq());
        p.setNameHi(src.getNameHi());
        p.setDescriptionHi(src.getDescriptionHi());
        repo.save(p);
        activity.record("CREATE", "Product", p.getId(), "Copy of " + src.getName());
        return ProductView.of(p);
    }

    @Transactional
    public void delete(Long id) {
        Product p = find(id);
        repo.delete(p);
        activity.record("DELETE", "Product", id, p.getName());
    }

    @Transactional
    public void setActive(List<Long> ids, boolean active) {
        repo.findAllById(ids).forEach(p -> p.setActive(active));
        activity.record(active ? "SHOW" : "HIDE", "Product", null, ids.size() + " product(s)");
    }

    @Transactional
    public void reorder(List<Long> ids) {
        for (int i = 0; i < ids.size(); i++) {
            int pos = i + 1;
            repo.findById(ids.get(i)).ifPresent(p -> p.setSortOrder(pos));
        }
        activity.record("REORDER", "Product", null, ids.size() + " items");
    }

    private Product find(Long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Product"));
    }

    private void apply(Product p, ProductRequest req, Long id) {
        p.setName(req.name().strip());
        String slug = Texts.slugify(Texts.orDefault(req.slug(), req.name()));
        if (slug.isEmpty()) {
            throw ApiException.badRequest("Product name must contain letters or numbers");
        }
        if (id == null ? repo.existsBySlug(slug) : repo.existsBySlugAndIdNot(slug, id)) {
            throw ApiException.conflict("Another product already uses the URL name '" + slug + "'");
        }
        p.setSlug(slug);
        p.setDescription(Texts.clip(req.description(), 1000));
        p.setMaterial(Texts.clip(req.material(), 200));
        p.setSizes(Texts.clip(req.sizes(), 200));
        p.setPacking(Texts.clip(req.packing(), 200));
        p.setImageUrl(Texts.clip(req.imageUrl(), 500));
        p.setImageFit(Boolean.TRUE.equals(req.imageFit()));
        p.setFeatured(Boolean.TRUE.equals(req.featured()));
        if (req.sortOrder() != null) {
            p.setSortOrder(req.sortOrder());
        }
        if (req.active() != null) {
            p.setActive(req.active());
        }
        p.setPriceInr(req.priceInr());
        p.setPriceUsd(req.priceUsd());
        p.setPriceUnit(Texts.clip(req.priceUnit(), 30));
        p.setMoq(Texts.clip(req.moq(), 100));
        p.setNameHi(Texts.clip(req.nameHi(), 160));
        p.setDescriptionHi(Texts.clip(req.descriptionHi(), 1500));
        p.getGallery().clear();
        if (req.gallery() != null) {
            req.gallery().stream().map(Texts::clean).filter(java.util.Objects::nonNull).distinct().limit(12)
                    .forEach(p.getGallery()::add);
        }
        Set<Category> cats = new LinkedHashSet<>();
        if (req.categoryIds() != null && !req.categoryIds().isEmpty()) {
            cats.addAll(categories.findAllById(req.categoryIds()));
            if (cats.size() != new LinkedHashSet<>(req.categoryIds()).size()) {
                throw ApiException.badRequest("One of the selected filters no longer exists. Refresh the page.");
            }
        }
        p.getCategories().clear();
        p.getCategories().addAll(cats);
    }

    private String uniqueSlug(String base, Long id) {
        String slug = base;
        int n = 2;
        while (id == null ? repo.existsBySlug(slug) : repo.existsBySlugAndIdNot(slug, id)) {
            slug = base + "-" + n++;
        }
        return slug;
    }
}
