package com.rsvediq.repository;

import com.rsvediq.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findAllByOrderBySortOrderAscIdAsc();
    List<Product> findByActiveTrueOrderBySortOrderAscIdAsc();
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, Long id);
    long countByActiveTrue();

    @Query("select count(p) from Product p join p.categories c where c.id = :categoryId")
    long countByCategory(@Param("categoryId") Long categoryId);
}
