package com.khantrader.erp.ap.repository;

import com.khantrader.erp.ap.entity.ApInvoiceEntity;
import com.khantrader.erp.ap.entity.ApInvoiceLineEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApInvoiceLineRepository extends JpaRepository<ApInvoiceLineEntity, Long> {

    List<ApInvoiceLineEntity> findByInvoiceOrderByLineNumber(ApInvoiceEntity invoice);

    List<ApInvoiceLineEntity> findByInvoice(ApInvoiceEntity invoice);
}
