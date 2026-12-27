package com.rsvediq.repository;

import com.rsvediq.entity.Quotation;
import com.rsvediq.entity.QuotationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuotationRepository extends JpaRepository<Quotation, Long> {
    Optional<Quotation> findByPublicToken(String token);

    List<Quotation> findByBuyerEmailIgnoreCaseOrderByCreatedAtDesc(String email);

    List<Quotation> findByEnquiryId(Long enquiryId);

    long countByStatus(QuotationStatus status);

    @Query("select q from Quotation q where (:status is null or q.status = :status) and (:q is null or "
            + "lower(q.number) like lower(concat('%', :q, '%')) or lower(q.buyerName) like lower(concat('%', :q, '%')) or "
            + "lower(q.buyerCompany) like lower(concat('%', :q, '%')) or lower(q.buyerEmail) like lower(concat('%', :q, '%')))")
    Page<Quotation> search(@Param("status") QuotationStatus status, @Param("q") String q, Pageable pageable);
}
