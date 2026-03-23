package com.khantrader.erp.ap.repository;

import com.khantrader.erp.ap.entity.SupplierEntity;
import com.khantrader.erp.core.entity.CompanyEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SupplierRepository extends JpaRepository<SupplierEntity, Long> {

    Optional<SupplierEntity> findByCompanyAndSupplierCode(CompanyEntity company, String supplierCode);

    List<SupplierEntity> findByCompanyAndActive(CompanyEntity company, boolean active);

    @Query("SELECT s FROM SupplierEntity s WHERE s.company.id = :companyId " +
           "AND s.active = true " +
           "AND (:search IS NULL OR UPPER(s.supplierName) LIKE UPPER(CONCAT('%', :search, '%')) " +
           "     OR UPPER(s.supplierCode) LIKE UPPER(CONCAT('%', :search, '%')))")
    Page<SupplierEntity> searchByName(@Param("companyId") Long companyId,
                                      @Param("search") String search,
                                      Pageable pageable);

    boolean existsByCompanyAndSupplierCodeAndIdNot(CompanyEntity company, String supplierCode, Long id);

    boolean existsByCompanyAndSupplierCode(CompanyEntity company, String supplierCode);
}
