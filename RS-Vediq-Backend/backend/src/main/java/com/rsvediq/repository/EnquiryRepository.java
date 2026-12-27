package com.rsvediq.repository;

import com.rsvediq.entity.Enquiry;
import com.rsvediq.entity.EnquiryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface EnquiryRepository extends JpaRepository<Enquiry, Long> {

    @Query("select e from Enquiry e where (:status is null or e.status = :status) "
            + "and (:kind is null or coalesce(e.kind, 'QUOTE') = :kind) and (:q is null or "
            + "lower(e.name) like lower(concat('%', :q, '%')) or lower(e.company) like lower(concat('%', :q, '%')) or "
            + "lower(e.email) like lower(concat('%', :q, '%')) or lower(e.phone) like lower(concat('%', :q, '%')) or "
            + "lower(e.location) like lower(concat('%', :q, '%')) or lower(e.product) like lower(concat('%', :q, '%')) or "
            + "lower(e.message) like lower(concat('%', :q, '%')))")
    Page<Enquiry> search(@Param("status") EnquiryStatus status, @Param("kind") String kind, @Param("q") String q, Pageable pageable);

    List<Enquiry> findByEmailIgnoreCaseOrderByCreatedAtDesc(String email);

    long countByKind(String kind);

    long countByStatus(EnquiryStatus status);

    long countByCreatedAtAfter(LocalDateTime after);

    List<Enquiry> findByCreatedAtAfter(LocalDateTime after);

    List<Enquiry> findTop5ByOrderByCreatedAtDesc();

    /** Open enquiries whose follow-up date is today or earlier. */
    Page<Enquiry> findByFollowUpDateLessThanEqualAndStatusIn(LocalDate date, Collection<EnquiryStatus> statuses, Pageable pageable);

    long countByFollowUpDateLessThanEqualAndStatusIn(LocalDate date, Collection<EnquiryStatus> statuses);

    long countBySourceIpAndCreatedAtAfter(String sourceIp, LocalDateTime after);
}
