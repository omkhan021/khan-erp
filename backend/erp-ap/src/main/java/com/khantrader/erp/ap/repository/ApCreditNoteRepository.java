package com.khantrader.erp.ap.repository;

import com.khantrader.erp.ap.entity.ApCreditNoteEntity;
import com.khantrader.erp.ap.entity.SupplierEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApCreditNoteRepository extends JpaRepository<ApCreditNoteEntity, Long> {

    List<ApCreditNoteEntity> findByCompanyAndSupplier(CompanyEntity company, SupplierEntity supplier);

    List<ApCreditNoteEntity> findByCompanyAndStatus(CompanyEntity company, String status);
}
