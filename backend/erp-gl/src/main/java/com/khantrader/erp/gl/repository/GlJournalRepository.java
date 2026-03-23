package com.khantrader.erp.gl.repository;

import com.khantrader.erp.gl.entity.GlJournalEntity;
import com.khantrader.erp.gl.entity.GlJournalStatus;
import com.khantrader.erp.gl.entity.GlJournalType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface GlJournalRepository extends JpaRepository<GlJournalEntity, Long> {

    List<GlJournalEntity> findByCompanyIdAndFiscalPeriodId(Long companyId, Long fiscalPeriodId);

    Page<GlJournalEntity> findByCompanyIdAndFiscalPeriodId(Long companyId, Long fiscalPeriodId, Pageable pageable);

    List<GlJournalEntity> findByStatus(GlJournalStatus status);

    Page<GlJournalEntity> findByCompanyId(Long companyId, Pageable pageable);

    Page<GlJournalEntity> findByCompanyIdAndStatus(Long companyId, GlJournalStatus status, Pageable pageable);

    Page<GlJournalEntity> findByCompanyIdAndJournalType(Long companyId, GlJournalType journalType, Pageable pageable);

    /** Drill-down from a source-module document to its GL journal. */
    Optional<GlJournalEntity> findBySourceModuleAndSourceDocumentId(String sourceModule, Long sourceDocumentId);

    List<GlJournalEntity> findBySourceModuleAndSourceDocumentId(String sourceModule, Long sourceDocumentId,
                                                                 Pageable pageable);

    /** Check whether any unposted journals exist for a period (used before closing). */
    @Query("""
            SELECT COUNT(j) FROM GlJournalEntity j
            WHERE j.fiscalPeriodId = :periodId
              AND j.status NOT IN ('POSTED', 'VOID', 'REVERSED')
            """)
    long countUnpostedByFiscalPeriod(@Param("periodId") Long periodId);

    /** Journal listing report — journals within a date range for a company. */
    @Query("""
            SELECT j FROM GlJournalEntity j
            WHERE j.companyId = :companyId
              AND j.journalDate BETWEEN :fromDate AND :toDate
            ORDER BY j.journalDate, j.journalNumber
            """)
    List<GlJournalEntity> findByCompanyIdAndDateRange(
            @Param("companyId") Long companyId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    @Query("""
            SELECT j FROM GlJournalEntity j
            WHERE j.companyId = :companyId
              AND j.journalDate BETWEEN :fromDate AND :toDate
              AND j.journalType = :journalType
            ORDER BY j.journalDate, j.journalNumber
            """)
    List<GlJournalEntity> findByCompanyIdAndDateRangeAndType(
            @Param("companyId") Long companyId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("journalType") GlJournalType journalType);

    boolean existsByJournalNumber(String journalNumber);

    /** Latest journal number prefix sequence for number generation. */
    @Query(value = "SELECT MAX(j.journal_number) FROM GL_JOURNALS j WHERE j.journal_number LIKE :prefix || '%'",
           nativeQuery = true)
    Optional<String> findMaxJournalNumberWithPrefix(@Param("prefix") String prefix);
}
