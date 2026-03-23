package com.khantrader.erp.ar.repository;

import com.khantrader.erp.ar.entity.ArReceiptEntity;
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

/**
 * Spring Data JPA repository for {@link ArReceiptEntity}.
 */
@Repository
public interface ArReceiptRepository extends JpaRepository<ArReceiptEntity, Long> {

    Page<ArReceiptEntity> findByCompanyAndStatus(CompanyEntity company, String status,
                                                  Pageable pageable);

    Page<ArReceiptEntity> findByCompanyAndCustomerId(CompanyEntity company,
                                                      Long customerId,
                                                      Pageable pageable);

    Page<ArReceiptEntity> findByCompany(CompanyEntity company, Pageable pageable);

    List<ArReceiptEntity> findByCustomerIdAndStatus(Long customerId, String status);

    List<ArReceiptEntity> findByCompanyAndFiscalPeriod(CompanyEntity company,
                                                        FiscalPeriodEntity fiscalPeriod);

    @Query("SELECT r FROM ArReceiptEntity r " +
           "WHERE r.customer.id = :customerId " +
           "AND r.receiptDate BETWEEN :from AND :to " +
           "ORDER BY r.receiptDate ASC")
    List<ArReceiptEntity> findByCustomerAndDateRange(@Param("customerId") Long customerId,
                                                      @Param("from") LocalDate from,
                                                      @Param("to") LocalDate to);
}
