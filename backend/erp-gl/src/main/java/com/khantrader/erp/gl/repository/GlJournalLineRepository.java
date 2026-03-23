package com.khantrader.erp.gl.repository;

import com.khantrader.erp.gl.entity.GlAccountEntity;
import com.khantrader.erp.gl.entity.GlJournalEntity;
import com.khantrader.erp.gl.entity.GlJournalLineEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface GlJournalLineRepository extends JpaRepository<GlJournalLineEntity, Long> {

    List<GlJournalLineEntity> findByJournal(GlJournalEntity journal);

    List<GlJournalLineEntity> findByJournalOrderByLineNumber(GlJournalEntity journal);

    List<GlJournalLineEntity> findByAccount(GlAccountEntity account);

    /**
     * Account activity report — all posted lines for an account within a date range.
     */
    @Query("""
            SELECT l FROM GlJournalLineEntity l
            JOIN l.journal j
            WHERE l.account.id = :accountId
              AND j.status = 'POSTED'
              AND j.journalDate BETWEEN :fromDate AND :toDate
            ORDER BY j.journalDate, j.journalNumber, l.lineNumber
            """)
    List<GlJournalLineEntity> findPostedLinesByAccountAndDateRange(
            @Param("accountId") Long accountId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);
}
