package com.khantrader.erp.ar.repository;

import com.khantrader.erp.ar.entity.ArInvoiceEntity;
import com.khantrader.erp.ar.entity.ArReceiptAllocationEntity;
import com.khantrader.erp.ar.entity.ArReceiptEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

/**
 * Spring Data JPA repository for {@link ArReceiptAllocationEntity}.
 */
@Repository
public interface ArReceiptAllocationRepository extends JpaRepository<ArReceiptAllocationEntity, Long> {

    List<ArReceiptAllocationEntity> findByReceipt(ArReceiptEntity receipt);

    List<ArReceiptAllocationEntity> findByInvoice(ArInvoiceEntity invoice);

    /**
     * Returns the total amount allocated against a given invoice across all posted receipts.
     */
    @Query("SELECT COALESCE(SUM(a.allocatedAmount), 0) FROM ArReceiptAllocationEntity a " +
           "WHERE a.invoice.id = :invoiceId " +
           "AND a.receipt.status = 'POSTED'")
    BigDecimal sumAllocatedByInvoice(@Param("invoiceId") Long invoiceId);
}
