package com.rsvediq.repository;

import com.rsvediq.entity.OrderStatus;
import com.rsvediq.entity.SalesOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {
    Optional<SalesOrder> findByPublicToken(String token);

    List<SalesOrder> findByBuyerEmailIgnoreCaseOrderByCreatedAtDesc(String email);

    long countByStatus(OrderStatus status);

    long countByStatusIn(Collection<OrderStatus> statuses);

    @Query("select o from SalesOrder o where (:status is null or o.status = :status) and (:q is null or "
            + "lower(o.number) like lower(concat('%', :q, '%')) or lower(o.buyerName) like lower(concat('%', :q, '%')) or "
            + "lower(o.buyerCompany) like lower(concat('%', :q, '%')) or lower(o.trackingNumber) like lower(concat('%', :q, '%')))")
    Page<SalesOrder> search(@Param("status") OrderStatus status, @Param("q") String q, Pageable pageable);
}
