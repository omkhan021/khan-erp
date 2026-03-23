package com.khantrader.erp.ar.repository;

import com.khantrader.erp.ar.entity.ArPrepaymentEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for {@link ArPrepaymentEntity}.
 */
@Repository
public interface ArPrepaymentRepository extends JpaRepository<ArPrepaymentEntity, Long> {

    List<ArPrepaymentEntity> findByCompanyAndCustomerIdAndStatus(
            CompanyEntity company, Long customerId, String status);

    Page<ArPrepaymentEntity> findByCompany(CompanyEntity company, Pageable pageable);

    Page<ArPrepaymentEntity> findByCompanyAndCustomerId(CompanyEntity company,
                                                         Long customerId,
                                                         Pageable pageable);
}
