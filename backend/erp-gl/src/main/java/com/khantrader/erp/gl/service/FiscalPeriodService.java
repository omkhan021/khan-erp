package com.khantrader.erp.gl.service;

import com.khantrader.erp.core.entity.FiscalPeriodEntity;
import com.khantrader.erp.core.repository.FiscalPeriodRepository;
import com.khantrader.erp.gl.exception.FiscalPeriodClosedException;
import com.khantrader.erp.gl.exception.GlException;
import com.khantrader.erp.gl.exception.GlResourceNotFoundException;
import com.khantrader.erp.gl.repository.GlJournalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages fiscal period lifecycle: open, close and validation.
 * Depends on {@code FiscalPeriodRepository} and {@code FiscalPeriodEntity} from erp-core.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FiscalPeriodService {

    private final FiscalPeriodRepository fiscalPeriodRepository;
    private final GlJournalRepository glJournalRepository;

    // --------------------------------------------------------------------- read

    @Transactional(readOnly = true)
    public List<FiscalPeriodEntity> getByCompanyAndYear(Long companyId, Long fiscalYearId) {
        log.debug("Fetching fiscal periods for company={} year={}", companyId, fiscalYearId);
        return fiscalPeriodRepository.findByCompanyIdAndFiscalYearIdOrderByPeriodNumber(companyId, fiscalYearId);
    }

    // ------------------------------------------------------------------- writes

    @Transactional
    public FiscalPeriodEntity openPeriod(Long periodId) {
        log.info("Opening fiscal period id={}", periodId);
        FiscalPeriodEntity period = findPeriodOrThrow(periodId);

        if ("OPEN".equals(period.getStatus())) {
            log.warn("Fiscal period {} is already open.", periodId);
            return period;
        }
        if ("CLOSED".equals(period.getStatus())) {
            throw new GlException("Cannot re-open a closed fiscal period " + periodId
                    + ". Create an adjustment period instead.");
        }

        period.setStatus("OPEN");
        FiscalPeriodEntity saved = fiscalPeriodRepository.save(period);
        log.info("Fiscal period {} opened successfully.", periodId);
        return saved;
    }

    @Transactional
    public FiscalPeriodEntity closePeriod(Long periodId) {
        log.info("Closing fiscal period id={}", periodId);
        FiscalPeriodEntity period = findPeriodOrThrow(periodId);

        if ("CLOSED".equals(period.getStatus())) {
            log.warn("Fiscal period {} is already closed.", periodId);
            return period;
        }

        long unpostedCount = glJournalRepository.countUnpostedByFiscalPeriod(periodId);
        if (unpostedCount > 0) {
            throw new GlException(
                    "Cannot close fiscal period " + periodId
                            + ": " + unpostedCount + " unposted journal(s) exist. "
                            + "Post or void all journals before closing the period.");
        }

        period.setStatus("CLOSED");
        FiscalPeriodEntity saved = fiscalPeriodRepository.save(period);
        log.info("Fiscal period {} closed successfully.", periodId);
        return saved;
    }

    // ---------------------------------------------------------------- validation

    /**
     * Ensures the period is in OPEN status.
     * Called by {@link GlJournalService} before creating or posting journals.
     *
     * @throws FiscalPeriodClosedException if the period is not OPEN
     */
    @Transactional(readOnly = true)
    public void validatePeriodOpen(Long periodId) {
        FiscalPeriodEntity period = findPeriodOrThrow(periodId);
        if (!"OPEN".equals(period.getStatus())) {
            throw new FiscalPeriodClosedException(periodId);
        }
    }

    // ------------------------------------------------------------------ private

    private FiscalPeriodEntity findPeriodOrThrow(Long periodId) {
        return fiscalPeriodRepository.findById(periodId)
                .orElseThrow(() -> new GlResourceNotFoundException("FiscalPeriod", periodId));
    }
}
