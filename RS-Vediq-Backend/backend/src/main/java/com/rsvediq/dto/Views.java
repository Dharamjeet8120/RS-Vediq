package com.rsvediq.dto;

import com.rsvediq.entity.AdminRole;
import com.rsvediq.entity.AdminUser;
import com.rsvediq.entity.Category;
import com.rsvediq.entity.Design;
import com.rsvediq.entity.DesignGroup;
import com.rsvediq.entity.Product;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Response shapes sent to the admin panel and the website. */
public final class Views {

    private Views() {
    }

    public record PageView<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <E, T> PageView<T> of(Page<E> p, Function<E, T> map) {
            return new PageView<>(p.getContent().stream().map(map).toList(), p.getNumber(), p.getSize(),
                    p.getTotalElements(), p.getTotalPages());
        }
    }

    public record AdminUserView(Long id, String name, String email, AdminRole role, boolean active,
                                LocalDateTime lastLoginAt, LocalDateTime createdAt, boolean twoFactor) {
        public static AdminUserView of(AdminUser u) {
            return new AdminUserView(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.isActive(),
                    u.getLastLoginAt(), u.getCreatedAt(), u.isTotpEnabled());
        }
    }

    public record LoginResponse(String token, long expiresIn, AdminUserView admin) {
    }

    public record CategoryRef(Long id, String name, String slug) {
        public static CategoryRef of(Category c) {
            return new CategoryRef(c.getId(), c.getName(), c.getSlug());
        }
    }

    public record CategoryView(Long id, String name, String slug, int sortOrder, boolean active, long productCount) {
        public static CategoryView of(Category c, long count) {
            return new CategoryView(c.getId(), c.getName(), c.getSlug(), c.getSortOrder(), c.isActive(), count);
        }
    }

    public record ProductView(Long id, String name, String slug, String description, String material, String sizes,
                              String packing, String imageUrl, boolean imageFit, boolean featured, int sortOrder,
                              boolean active, List<CategoryRef> categories, List<String> gallery,
                              java.math.BigDecimal priceInr, java.math.BigDecimal priceUsd, String priceUnit, String moq,
                              String nameHi, String descriptionHi, LocalDateTime updatedAt) {
        public static ProductView of(Product p) {
            return new ProductView(p.getId(), p.getName(), p.getSlug(), p.getDescription(), p.getMaterial(),
                    p.getSizes(), p.getPacking(), p.getImageUrl(), p.isImageFit(), p.isFeatured(), p.getSortOrder(),
                    p.isActive(), p.getCategories().stream().map(CategoryRef::of).toList(), List.copyOf(p.getGallery()),
                    p.getPriceInr(), p.getPriceUsd(), p.getPriceUnit(), p.getMoq(), p.getNameHi(), p.getDescriptionHi(), p.getUpdatedAt());
        }
    }

    public record DesignGroupView(Long id, String name, String slug, int sortOrder, boolean active, long designCount) {
        public static DesignGroupView of(DesignGroup g, long count) {
            return new DesignGroupView(g.getId(), g.getName(), g.getSlug(), g.getSortOrder(), g.isActive(), count);
        }
    }

    public record DesignView(Long id, String code, Long groupId, String groupName, String imageUrl, String title,
                             String colours, int sortOrder, boolean active) {
        public static DesignView of(Design d) {
            return new DesignView(d.getId(), d.getCode(), d.getGroup().getId(), d.getGroup().getName(),
                    d.getImageUrl(), d.getTitle(), d.getColours(), d.getSortOrder(), d.isActive());
        }
    }

    public record BuyerLoginResponse(String token, long expiresIn, Map<String, Object> buyer) {
    }

    /** What a buyer may see about their own account (no internal notes or tags). */
    public static Map<String, Object> buyerSelf(com.rsvediq.entity.Buyer b) {
        Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("name", b.getName());
        m.put("company", b.getCompany());
        m.put("email", b.getEmail());
        m.put("phone", b.getPhone());
        m.put("location", b.getLocation());
        m.put("gstNumber", b.getGstNumber());
        m.put("address", b.getAddress());
        m.put("status", b.getStatus().name());
        return m;
    }

    /** First step of a login when two-step verification is on. */
    public record TwoFactorChallenge(boolean twoFactorRequired, String challenge) {
    }
}
