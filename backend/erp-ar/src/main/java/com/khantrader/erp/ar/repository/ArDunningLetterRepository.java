package com.khantrader.erp.ar.repository;

import com.khantrader.erp.ar.entity.ArDunningLetterEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link ArDunningLetterEntity}.
 */
@Repository
public interface ArDunningLetterRepository extends JpaRepository<ArDunningLetterEntity, Long> {

    Page<ArDunningLetterEntity> findByCompany(CompanyEntity company, Pageable pageable);

    Page<ArDunningLetterEntity> findByCompanyAndCustomerId(CompanyEntity company,
                                                           Long customerId,
                                                           Pageable pageable);

    /**
     * Returns the most recently generated dunning letter for a given customer.
     */
    @Query("SELECT d FROM ArDunningLetterEntity d " +
           "WHERE d.company.id = :companyId " +
           "AND d.customer.id = :customerId " +
           "ORDER BY d.generatedDate DESC")
    Optional<ArDunningLetterEntity> findLatestByCustomer(@Param("companyId") Long companyId,
                                                          @Param("customerId") Long customerId);
}
