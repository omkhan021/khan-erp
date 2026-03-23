package com.khantrader.erp.ar.repository;

import com.khantrader.erp.ar.entity.CustomerEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link CustomerEntity}.
 */
@Repository
public interface CustomerRepository extends JpaRepository<CustomerEntity, Long> {

    /**
     * Finds a customer by company and customer code. Used for duplicate-code validation.
     */
    Optional<CustomerEntity> findByCompanyIdAndCustomerCode(Long companyId, String customerCode);

    /**
     * Returns paginated active or inactive customers for a company.
     */
    Page<CustomerEntity> findByCompanyIdAndActive(Long companyId, boolean active, Pageable pageable);

    /**
     * Full-text search on customer name or code within a company (case-insensitive).
     */
    @Query("SELECT c FROM CustomerEntity c " +
           "WHERE c.company.id = :companyId " +
           "AND c.active = true " +
           "AND (LOWER(c.customerName) LIKE LOWER(CONCAT('%',:search,'%')) " +
           "     OR LOWER(c.customerCode) LIKE LOWER(CONCAT('%',:search,'%')))")
    Page<CustomerEntity> searchByName(@Param("companyId") Long companyId,
                                      @Param("search") String search,
                                      Pageable pageable);
}
