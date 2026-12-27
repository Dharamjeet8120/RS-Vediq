package com.rsvediq.repository;

import com.rsvediq.entity.Buyer;
import com.rsvediq.entity.BuyerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BuyerRepository extends JpaRepository<Buyer, Long> {
    Optional<Buyer> findByEmailIgnoreCase(String email);

    long countByStatus(BuyerStatus status);

    @Query("select b from Buyer b where (:status is null or b.status = :status) and (:q is null or "
            + "lower(b.name) like lower(concat('%', :q, '%')) or lower(b.company) like lower(concat('%', :q, '%')) or "
            + "lower(b.email) like lower(concat('%', :q, '%')) or lower(b.phone) like lower(concat('%', :q, '%')) or "
            + "lower(b.location) like lower(concat('%', :q, '%')) or lower(b.tags) like lower(concat('%', :q, '%')))")
    Page<Buyer> search(@Param("status") BuyerStatus status, @Param("q") String q, Pageable pageable);
}
