package com.khantrader.erp.ap.repository;

import com.khantrader.erp.ap.entity.ApInvoiceEntity;
import com.khantrader.erp.ap.entity.ApInvoiceStatus;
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
public interface ApInvoiceRepository extends JpaRepository<ApInvoiceEntity, Long> {

    Page<ApInvoiceEntity> findByCompanyAndStatus(CompanyEntity company, ApInvoiceStatus status,
                                                  Pageable pageable);

    Page<ApInvoiceEntity> findByCompanyAndSupplier(CompanyEntity company, SupplierEntity supplier,
                                                    Pageable pageable);

    Page<ApInvoiceEntity> findByCompany(CompanyEntity company, Pageable pageable);

    List<ApInvoiceEntity> findByCompanyAndFiscalPeriod(CompanyEntity company,
                                                        FiscalPeriodEntity fiscalPeriod);

    @Query("SELECT i FROM ApInvoiceEntity i " +
           "WHERE i.company.id = :companyId " +
           "AND i.status IN ('POSTED', 'PARTIALLY_PAID') " +
           "AND i.dueDate < :today " +
           "ORDER BY i.dueDate ASC")
    List<ApInvoiceEntity> findOverdueInvoices(@Param("companyId") Long companyId,
                                               @Param("today") LocalDate today);

    @Query("SELECT i FROM ApInvoiceEntity i " +
           "WHERE i.company.id = :companyId " +
           "AND i.status IN ('POSTED', 'PARTIALLY_PAID') " +
           "ORDER BY i.supplier.id, i.dueDate ASC")
    List<ApInvoiceEntity> getAgingData(@Param("companyId") Long companyId);

    @Query("SELECT i FROM ApInvoiceEntity i " +
           "WHERE i.supplier.id = :supplierId " +
           "AND i.status IN ('POSTED', 'PARTIALLY_PAID') " +
           "ORDER BY i.dueDate ASC")
    List<ApInvoiceEntity> findOpenInvoicesBySupplier(@Param("supplierId") Long supplierId);

    boolean existsByCompanyAndSupplierAndStatusIn(CompanyEntity company, SupplierEntity supplier,
                                                   List<ApInvoiceStatus> statuses);

    @Query("SELECT i FROM ApInvoiceEntity i " +
           "WHERE i.supplier.id = :supplierId " +
           "AND i.invoiceDate BETWEEN :from AND :to " +
           "ORDER BY i.invoiceDate ASC")
    List<ApInvoiceEntity> findBySupplierAndDateRange(@Param("supplierId") Long supplierId,
                                                      @Param("from") LocalDate from,
                                                      @Param("to") LocalDate to);

    @Query("SELECT i FROM ApInvoiceEntity i " +
           "WHERE i.company.id = :companyId " +
           "AND i.status = 'POSTED' " +
           "AND i.invoiceDate BETWEEN :from AND :to " +
           "ORDER BY i.invoiceDate ASC")
    List<ApInvoiceEntity> findPostedByCompanyAndDateRange(@Param("companyId") Long companyId,
                                                           @Param("from") LocalDate from,
                                                           @Param("to") LocalDate to);
}
