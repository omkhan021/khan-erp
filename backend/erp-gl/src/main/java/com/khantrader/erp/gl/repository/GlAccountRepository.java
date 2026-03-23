package com.khantrader.erp.gl.repository;

import com.khantrader.erp.gl.entity.GlAccountEntity;
import com.khantrader.erp.gl.entity.GlAccountType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GlAccountRepository extends JpaRepository<GlAccountEntity, Long> {

    Optional<GlAccountEntity> findByCompanyIdAndAccountCode(Long companyId, String accountCode);

    List<GlAccountEntity> findByCompanyIdAndAccountType(Long companyId, GlAccountType accountType);

    /** Returns only postable (non-header) accounts for a company. */
    List<GlAccountEntity> findByCompanyIdAndIsHeaderFalse(Long companyId);

    List<GlAccountEntity> findAllByCompanyIdOrderByAccountCode(Long companyId);

    Page<GlAccountEntity> findAllByCompanyId(Long companyId, Pageable pageable);

    /** Returns root-level accounts (those without a parent). */
    List<GlAccountEntity> findByCompanyIdAndParentAccountIsNullOrderByAccountCode(Long companyId);

    /** Returns active, non-header accounts eligible for direct posting. */
    @Query("""
            SELECT a FROM GlAccountEntity a
            WHERE a.companyId = :companyId
              AND a.isHeader = false
              AND a.allowDirectPosting = true
            ORDER BY a.accountCode
            """)
    List<GlAccountEntity> findAllowedPostingAccounts(@Param("companyId") Long companyId);

    boolean existsByCompanyIdAndAccountCode(Long companyId, String accountCode);
}
