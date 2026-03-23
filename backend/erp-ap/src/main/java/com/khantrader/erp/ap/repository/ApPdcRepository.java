package com.khantrader.erp.ap.repository;

import com.khantrader.erp.ap.entity.ApPdcEntity;
import com.khantrader.erp.ap.entity.ApPdcStatus;
import com.khantrader.erp.core.entity.CompanyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ApPdcRepository extends JpaRepository<ApPdcEntity, Long> {

    List<ApPdcEntity> findByCompanyAndStatus(CompanyEntity company, ApPdcStatus status);

    @Query("SELECT p FROM ApPdcEntity p " +
           "WHERE p.company.id = :companyId " +
           "AND p.status = 'PENDING' " +
           "AND p.chequeDate BETWEEN :from AND :to " +
           "ORDER BY p.chequeDate ASC")
    List<ApPdcEntity> findMaturingCheques(@Param("companyId") Long companyId,
                                           @Param("from") LocalDate from,
                                           @Param("to") LocalDate to);
}
