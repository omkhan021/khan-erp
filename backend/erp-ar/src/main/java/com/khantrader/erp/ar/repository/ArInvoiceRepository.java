package com.khantrader.erp.ar.repository;

import com.khantrader.erp.ar.entity.ArInvoiceEntity;
import com.khantrader.erp.ar.entity.ArInvoiceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Spring Data JPA repository for {@link ArInvoiceEntity}.
 */
@Repository
public interface ArInvoiceRepository extends JpaRepository<ArInvoiceEntity, Long> {

    Page<ArInvoiceEntity> findByCompanyIdAndStatus(Long companyId,
                                                   ArInvoiceStatus status,
                                                   Pageable pageable);

    Page<ArInvoiceEntity> findByCustomerIdAndStatusIn(Long customerId,
                                                       List<ArInvoiceStatus> statuses,
                                                       Pageable pageable);

    Page<ArInvoiceEntity> findByCompanyIdAndCustomerId(Long companyId,
                                                        Long customerId,
                                                        Pageable pageable);

    @Query("SELECT i FROM ArInvoiceEntity i " +
           "WHERE i.company.id = :cid " +
           "AND i.status IN ('POSTED','PARTIALLY_RECEIVED') " +
           "AND i.dueDate < :today " +
           "ORDER BY i.dueDate ASC")
    List<ArInvoiceEntity> findOverdueInvoices(@Param("cid") Long companyId,
                                               @Param("today") LocalDate today);

    List<ArInvoiceEntity> findByCompanyIdAndSalesOrderId(Long companyId, Long salesOrderId);

    @Query("SELECT i FROM ArInvoiceEntity i " +
           "WHERE i.company.id = :cid " +
           "AND i.status IN ('POSTED','PARTIALLY_RECEIVED') " +
           "ORDER BY i.customer.id, i.dueDate ASC")
    List<ArInvoiceEntity> findOutstandingInvoices(@Param("cid") Long companyId);

    @Query("SELECT i FROM ArInvoiceEntity i " +
           "WHERE i.customer.id = :customerId " +
           "AND i.status IN ('POSTED','PARTIALLY_RECEIVED') " +
           "ORDER BY i.dueDate ASC")
    List<ArInvoiceEntity> findOpenInvoicesByCustomer(@Param("customerId") Long customerId);

    boolean existsByCustomerIdAndStatusIn(Long customerId, List<ArInvoiceStatus> statuses);

    @Query("SELECT i FROM ArInvoiceEntity i " +
           "WHERE i.customer.id = :customerId " +
           "AND i.invoiceDate BETWEEN :from AND :to " +
           "ORDER BY i.invoiceDate ASC")
    List<ArInvoiceEntity> findByCustomerAndDateRange(@Param("customerId") Long customerId,
                                                      @Param("from") LocalDate from,
                                                      @Param("to") LocalDate to);

    @Query("SELECT i FROM ArInvoiceEntity i " +
           "WHERE i.company.id = :companyId " +
           "AND i.status = 'POSTED' " +
           "AND i.invoiceDate BETWEEN :from AND :to " +
           "ORDER BY i.invoiceDate ASC")
    List<ArInvoiceEntity> findPostedByCompanyAndDateRange(@Param("companyId") Long companyId,
                                                           @Param("from") LocalDate from,
                                                           @Param("to") LocalDate to);
}
