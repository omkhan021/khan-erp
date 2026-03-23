package com.khantrader.erp.gl.repository;

import com.khantrader.erp.gl.entity.GlRecurringJournalEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface GlRecurringJournalRepository extends JpaRepository<GlRecurringJournalEntity, Long> {

    List<GlRecurringJournalEntity> findByCompanyIdAndIsActiveTrue(Long companyId);

    /**
     * Returns active templates whose next run date is on or before the given date —
     * used by the scheduler to find what needs to be generated.
     */
    @Query("""
            SELECT r FROM GlRecurringJournalEntity r
            WHERE r.isActive = true
              AND r.nextRunDate <= :runDate
              AND (r.endDate IS NULL OR r.endDate >= :runDate)
            ORDER BY r.companyId, r.nextRunDate
            """)
    List<GlRecurringJournalEntity> findDueTemplates(@Param("runDate") LocalDate runDate);
}
