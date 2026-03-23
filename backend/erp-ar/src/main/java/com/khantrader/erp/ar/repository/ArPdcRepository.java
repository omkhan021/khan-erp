package com.khantrader.erp.ar.repository;

import com.khantrader.erp.ar.entity.ArPdcEntity;
import com.khantrader.erp.ar.entity.ArPdcStatus;
import com.khantrader.erp.core.entity.CompanyEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Spring Data JPA repository for {@link ArPdcEntity}.
 */
@Repository
public interface ArPdcRepository extends JpaRepository<ArPdcEntity, Long> {

    Page<ArPdcEntity> findByCompanyAndStatus(CompanyEntity company, ArPdcStatus status,
                                              Pageable pageable);

    Page<ArPdcEntity> findByCompany(CompanyEntity company, Pageable pageable);

    List<ArPdcEntity> findByCustomerIdAndStatus(Long customerId, ArPdcStatus status);

    /**
     * Finds PDC cheques maturing (due for deposit) within the given date range.
     */
    @Query("SELECT p FROM ArPdcEntity p " +
           "WHERE p.company.id = :companyId " +
           "AND p.status = 'PENDING' " +
           "AND p.chequeDate BETWEEN :from AND :to " +
           "ORDER BY p.chequeDate ASC")
    List<ArPdcEntity> findMaturingCheques(@Param("companyId") Long companyId,
                                           @Param("from") LocalDate from,
                                           @Param("to") LocalDate to);
}
