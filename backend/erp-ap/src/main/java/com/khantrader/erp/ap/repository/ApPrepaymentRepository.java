package com.khantrader.erp.ap.repository;

import com.khantrader.erp.ap.entity.ApPrepaymentEntity;
import com.khantrader.erp.ap.entity.SupplierEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApPrepaymentRepository extends JpaRepository<ApPrepaymentEntity, Long> {

    List<ApPrepaymentEntity> findByCompanyAndSupplierAndStatus(CompanyEntity company,
                                                                SupplierEntity supplier,
                                                                String status);

    List<ApPrepaymentEntity> findByCompanyAndSupplier(CompanyEntity company, SupplierEntity supplier);
}
