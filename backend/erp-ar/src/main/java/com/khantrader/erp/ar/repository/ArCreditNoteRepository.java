package com.khantrader.erp.ar.repository;

import com.khantrader.erp.ar.entity.ArCreditNoteEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for {@link ArCreditNoteEntity}.
 */
@Repository
public interface ArCreditNoteRepository extends JpaRepository<ArCreditNoteEntity, Long> {

    Page<ArCreditNoteEntity> findByCompanyAndCustomerId(CompanyEntity company,
                                                         Long customerId,
                                                         Pageable pageable);

    Page<ArCreditNoteEntity> findByCompany(CompanyEntity company, Pageable pageable);

    List<ArCreditNoteEntity> findByCompanyAndStatus(CompanyEntity company, String status);

    List<ArCreditNoteEntity> findByCustomerIdAndStatus(Long customerId, String status);
}
