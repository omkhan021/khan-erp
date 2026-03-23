package com.khantrader.erp.ap.service;

import com.khantrader.erp.ap.dto.ApPdcDto;
import com.khantrader.erp.ap.dto.CreateApPdcRequest;
import com.khantrader.erp.ap.entity.ApPaymentEntity;
import com.khantrader.erp.ap.entity.ApPaymentMethod;
import com.khantrader.erp.ap.entity.ApPaymentStatus;
import com.khantrader.erp.ap.entity.ApPdcEntity;
import com.khantrader.erp.ap.entity.ApPdcStatus;
import com.khantrader.erp.ap.entity.SupplierEntity;
import com.khantrader.erp.ap.repository.ApPdcRepository;
import com.khantrader.erp.ap.repository.SupplierRepository;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.core.exception.EntityNotFoundException;
import com.khantrader.erp.core.exception.ErpException;
import com.khantrader.erp.core.exception.ErrorCode;
import com.khantrader.erp.core.exception.ValidationException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for managing Post-Dated Cheques (PDC) payable to vendors.
 *
 * <p>PDCs follow the lifecycle: PENDING → PRESENTED → CLEARED (or BOUNCED).
 * When a cheque is cleared, a corresponding {@link ApPaymentEntity} is created
 * and linked to the PDC record. Bounced cheques are marked BOUNCED with a reason.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApPdcService {

    private final ApPdcRepository pdcRepository;
    private final SupplierRepository supplierRepository;
    private final ApPaymentService apPaymentService;
    private final EntityManager entityManager;

    /**
     * Issues a new Post-Dated Cheque in PENDING status.
     *
     * @param req       the PDC creation request
     * @param companyId the company scope
     * @return the saved PDC DTO
     */
    @Transactional
    public ApPdcDto createPdc(CreateApPdcRequest req, Long companyId) {
        log.info("Creating PDC cheque='{}' for supplier={}, company={}",
                req.chequeNumber(), req.supplierId(), companyId);

        SupplierEntity supplier = supplierRepository.findById(req.supplierId())
                .orElseThrow(() -> new EntityNotFoundException("Supplier", req.supplierId()));

        if (!supplier.isActive()) {
            throw new ValidationException("supplierId", "Supplier is inactive");
        }

        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);

        ApPdcEntity pdc = ApPdcEntity.builder()
                .company(company)
                .supplier(supplier)
                .chequeNumber(req.chequeNumber())
                .bankName(req.bankName())
                .chequeDate(req.chequeDate())
                .amount(req.amount())
                .currencyCode(req.currencyCode())
                .description(req.description())
                .status(ApPdcStatus.PENDING)
                .build();

        pdc = pdcRepository.save(pdc);
        log.info("PDC created: id={}, cheque='{}'", pdc.getId(), pdc.getChequeNumber());
        return toDto(pdc);
    }

    /**
     * Returns PDCs maturing between the given dates (status PENDING, chequeDate in range).
     *
     * @param companyId the company scope
     * @param from      start of the maturity date range (inclusive)
     * @param to        end of the maturity date range (inclusive)
     * @return list of maturing PDC DTOs ordered by cheque date
     */
    @Transactional(readOnly = true)
    public List<ApPdcDto> getMaturingCheques(Long companyId, LocalDate from, LocalDate to) {
        return pdcRepository.findMaturingCheques(companyId, from, to)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Returns all PDCs for a company, optionally filtered by status.
     *
     * @param companyId the company scope
     * @param status    optional status filter; if null all statuses are returned
     * @return list of PDC DTOs
     */
    @Transactional(readOnly = true)
    public List<ApPdcDto> getPdcs(Long companyId, ApPdcStatus status) {
        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        List<ApPdcEntity> pdcs;
        if (status != null) {
            pdcs = pdcRepository.findByCompanyAndStatus(company, status);
        } else {
            pdcs = pdcRepository.findAll().stream()
                    .filter(p -> p.getCompany().getId().equals(companyId))
                    .collect(Collectors.toList());
        }
        return pdcs.stream().map(this::toDto).collect(Collectors.toList());
    }

    /**
     * Returns a single PDC by ID.
     *
     * @param id the PDC ID
     * @return the PDC DTO
     */
    @Transactional(readOnly = true)
    public ApPdcDto getPdc(Long id) {
        return toDto(findPdcById(id));
    }

    /**
     * Advances a PENDING cheque to PRESENTED status.
     *
     * @param pdcId the PDC to present
     * @return the updated PDC DTO
     */
    @Transactional
    public ApPdcDto presentCheque(Long pdcId) {
        log.info("Presenting PDC id={}", pdcId);
        ApPdcEntity pdc = findPdcById(pdcId);

        if (pdc.getStatus() != ApPdcStatus.PENDING) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only PENDING cheques can be presented; current status: " + pdc.getStatus());
        }

        pdc.setStatus(ApPdcStatus.PRESENTED);
        pdc = pdcRepository.save(pdc);
        log.info("PDC id={} presented", pdcId);
        return toDto(pdc);
    }

    /**
     * Clears a PRESENTED cheque: advances to CLEARED and creates a system payment.
     *
     * <p>A corresponding {@link ApPaymentEntity} is created in POSTED status and
     * linked to the PDC record. The payment records the actual bank disbursement
     * triggered by cheque clearance.</p>
     *
     * @param pdcId the PDC to clear
     * @return the updated PDC DTO
     */
    @Transactional
    public ApPdcDto clearCheque(Long pdcId) {
        log.info("Clearing PDC id={}", pdcId);
        ApPdcEntity pdc = findPdcById(pdcId);

        if (pdc.getStatus() != ApPdcStatus.PRESENTED) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only PRESENTED cheques can be cleared; current status: " + pdc.getStatus());
        }

        // Create and post a system-generated payment linked to this PDC's supplier
        ApPaymentEntity payment = apPaymentService.createAndPostSystemPayment(
                pdc.getCompany(),
                pdc.getSupplier(),
                pdc.getAmount(),
                pdc.getCurrencyCode() != null ? pdc.getCurrencyCode() : "PKR",
                pdc.getChequeDate(),
                ApPaymentMethod.CHEQUE,
                pdc.getBankName(),
                pdc.getChequeNumber(),
                "PDC Cleared: " + pdc.getChequeNumber()
        );

        pdc.setStatus(ApPdcStatus.CLEARED);
        pdc.setPayment(payment);
        pdc = pdcRepository.save(pdc);
        log.info("PDC id={} cleared; payment id={}", pdcId, payment.getId());
        return toDto(pdc);
    }

    /**
     * Marks a PRESENTED cheque as BOUNCED.
     *
     * @param pdcId  the PDC to bounce
     * @param reason the bounce reason (e.g., "Insufficient funds")
     * @return the updated PDC DTO
     */
    @Transactional
    public ApPdcDto bounceCheque(Long pdcId, String reason) {
        log.info("Bouncing PDC id={}, reason='{}'", pdcId, reason);
        ApPdcEntity pdc = findPdcById(pdcId);

        if (pdc.getStatus() != ApPdcStatus.PRESENTED) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only PRESENTED cheques can be bounced; current status: " + pdc.getStatus());
        }

        pdc.setStatus(ApPdcStatus.BOUNCED);
        String existingDesc = pdc.getDescription() != null ? pdc.getDescription() + " | " : "";
        pdc.setDescription(existingDesc + "BOUNCED: " + reason);
        pdc = pdcRepository.save(pdc);
        log.info("PDC id={} bounced", pdcId);
        return toDto(pdc);
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private ApPdcEntity findPdcById(Long id) {
        return pdcRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ApPdc", id));
    }

    private ApPdcDto toDto(ApPdcEntity entity) {
        return new ApPdcDto(
                entity.getId(),
                entity.getCompany().getId(),
                entity.getSupplier().getId(),
                entity.getSupplier().getSupplierName(),
                entity.getChequeNumber(),
                entity.getBankName(),
                entity.getChequeDate(),
                entity.getAmount(),
                entity.getCurrencyCode(),
                entity.getStatus(),
                entity.getDescription(),
                entity.getPayment() != null ? entity.getPayment().getId() : null,
                entity.getMaturityReminderSent(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
