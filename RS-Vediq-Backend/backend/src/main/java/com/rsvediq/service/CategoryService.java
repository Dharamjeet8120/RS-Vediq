package com.rsvediq.service;

import com.rsvediq.dto.Dtos.CategoryRequest;
import com.rsvediq.dto.Views.CategoryView;
import com.rsvediq.entity.Category;
import com.rsvediq.exception.ApiException;
import com.rsvediq.repository.CategoryRepository;
import com.rsvediq.repository.ProductRepository;
import com.rsvediq.util.Texts;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Product filters (Men, Women, Kids, School, Sports...). */
@Service
public class CategoryService {

    private final CategoryRepository repo;
    private final ProductRepository products;
    private final ActivityService activity;

    public CategoryService(CategoryRepository repo, ProductRepository products, ActivityService activity) {
        this.repo = repo;
        this.products = products;
        this.activity = activity;
    }

    public List<CategoryView> list() {
        return repo.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(c -> CategoryView.of(c, products.countByCategory(c.getId()))).toList();
    }

    @Transactional
    public CategoryView create(CategoryRequest req) {
        Category c = new Category();
        apply(c, req, null);
        if (req.sortOrder() == null) {
            c.setSortOrder((int) repo.count() + 1);
        }
        repo.save(c);
        activity.record("CREATE", "Category", c.getId(), c.getName());
        return CategoryView.of(c, 0);
    }

    @Transactional
    public CategoryView update(Long id, CategoryRequest req) {
        Category c = repo.findById(id).orElseThrow(() -> ApiException.notFound("Category"));
        apply(c, req, id);
        activity.record("UPDATE", "Category", id, c.getName());
        return CategoryView.of(c, products.countByCategory(id));
    }

    @Transactional
    public void delete(Long id) {
        Category c = repo.findById(id).orElseThrow(() -> ApiException.notFound("Category"));
        long used = products.countByCategory(id);
        if (used > 0) {
            throw ApiException.conflict(used + " product(s) use this filter. Remove it from them first, or switch it off.");
        }
        repo.delete(c);
        activity.record("DELETE", "Category", id, c.getName());
    }

    @Transactional
    public void reorder(List<Long> ids) {
        for (int i = 0; i < ids.size(); i++) {
            int pos = i + 1;
            repo.findById(ids.get(i)).ifPresent(c -> c.setSortOrder(pos));
        }
        activity.record("REORDER", "Category", null, ids.size() + " items");
    }

    private void apply(Category c, CategoryRequest req, Long id) {
        c.setName(req.name().strip());
        String slug = Texts.slugify(Texts.orDefault(req.slug(), req.name()));
        if (slug.isEmpty()) {
            throw ApiException.badRequest("Name must contain letters or numbers");
        }
        boolean taken = id == null ? repo.existsBySlug(slug) : repo.existsBySlugAndIdNot(slug, id);
        if (taken) {
            throw ApiException.conflict("A filter with this name already exists");
        }
        c.setSlug(slug);
        if (req.sortOrder() != null) {
            c.setSortOrder(req.sortOrder());
        }
        if (req.active() != null) {
            c.setActive(req.active());
        }
    }
}
