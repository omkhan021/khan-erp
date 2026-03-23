package com.khantrader.erp.ap.repository;

import com.khantrader.erp.ap.entity.ApInvoiceEntity;
import com.khantrader.erp.ap.entity.ApPaymentAllocationEntity;
import com.khantrader.erp.ap.entity.ApPaymentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ApPaymentAllocationRepository extends JpaRepository<ApPaymentAllocationEntity, Long> {

    List<ApPaymentAllocationEntity> findByPayment(ApPaymentEntity payment);

    List<ApPaymentAllocationEntity> findByInvoice(ApInvoiceEntity invoice);

    @Query("SELECT COALESCE(SUM(a.allocatedAmount), 0) FROM ApPaymentAllocationEntity a " +
           "WHERE a.invoice.id = :invoiceId")
    BigDecimal sumAllocatedByInvoice(@Param("invoiceId") Long invoiceId);
}
