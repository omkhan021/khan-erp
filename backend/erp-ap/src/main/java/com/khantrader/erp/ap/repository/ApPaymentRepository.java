package com.khantrader.erp.ap.repository;

import com.khantrader.erp.ap.entity.ApPaymentEntity;
import com.khantrader.erp.ap.entity.ApPaymentStatus;
import com.khantrader.erp.ap.entity.SupplierEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.core.entity.FiscalPeriodEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ApPaymentRepository extends JpaRepository<ApPaymentEntity, Long> {

    Page<ApPaymentEntity> findByCompanyAndStatus(CompanyEntity company, ApPaymentStatus status,
                                                  Pageable pageable);

    Page<ApPaymentEntity> findByCompanyAndSupplier(CompanyEntity company, SupplierEntity supplier,
                                                    Pageable pageable);

    Page<ApPaymentEntity> findByCompany(CompanyEntity company, Pageable pageable);

    List<ApPaymentEntity> findByCompanyAndFiscalPeriod(CompanyEntity company,
                                                        FiscalPeriodEntity fiscalPeriod);

    @Query("SELECT p FROM ApPaymentEntity p " +
           "WHERE p.company.id = :companyId " +
           "AND p.paymentDate BETWEEN :from AND :to " +
           "ORDER BY p.paymentDate ASC")
    List<ApPaymentEntity> findByCompanyAndDateRange(@Param("companyId") Long companyId,
                                                     @Param("from") LocalDate from,
                                                     @Param("to") LocalDate to);
}
