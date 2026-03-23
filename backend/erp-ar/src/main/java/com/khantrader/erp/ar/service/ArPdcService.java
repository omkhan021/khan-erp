package com.khantrader.erp.ar.service;

import com.khantrader.erp.ar.dto.*;
import com.khantrader.erp.ar.entity.*;
import com.khantrader.erp.ar.repository.*;
import com.khantrader.erp.core.dto.PageResponse;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.core.entity.FiscalPeriodEntity;
import com.khantrader.erp.core.exception.EntityNotFoundException;
import com.khantrader.erp.core.exception.ErpException;
import com.khantrader.erp.core.exception.ErrorCode;
import com.khantrader.erp.core.exception.ValidationException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for AR post-dated cheque (PDC) management.
 *
 * <p>PDCs are tracked from receipt through deposit, clearance, or bounce.
 * When a cheque clears, an AR receipt is automatically created and posted.</p>
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class ArPdcService {

    private final ArPdcRepository pdcRepository;
    private final CustomerRepository customerRepository;
    private final ArReceiptService receiptService;
    private final EntityManager entityManager;

    @PreAuthorize("hasAuthority('AR_PDC_CREATE')")
    public ArPdcDto createPdc(CreateArPdcRequest req, Long companyId) {
        log.info("Creating AR PDC for customer={}, cheque={}, company={}",
                req.customerId(), req.chequeNumber(), companyId);

        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        CustomerEntity customer = customerRepository.findById(req.customerId())
                .orElseThrow(() -> new EntityNotFoundException("Customer", req.customerId()));

        if (!customer.isActive()) {
            throw new ValidationException("customerId", "Customer is inactive");
        }

        ArPdcEntity pdc = ArPdcEntity.builder()
                .company(company)
                .customer(customer)
                .chequeNumber(req.chequeNumber())
                .bankName(req.bankName())
                .chequeDate(req.chequeDate())
                .amount(req.amount())
                .currencyCode(req.currencyCode())
                .description(req.description())
                .status(ArPdcStatus.PENDING)
                .build();

        pdc = pdcRepository.save(pdc);
        log.info("AR PDC created: id={}, cheque='{}'", pdc.getId(), pdc.getChequeNumber());
        return toDto(pdc);
    }

    @PreAuthorize("hasAuthority('AR_PDC_UPDATE')")
    public ArPdcDto depositCheque(Long id) {
        log.info("Depositing AR PDC id={}", id);
        ArPdcEntity pdc = findPdcById(id);

        if (pdc.getStatus() != ArPdcStatus.PENDING) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only PENDING PDCs can be deposited");
        }

        pdc.setStatus(ArPdcStatus.DEPOSITED);
        pdc = pdcRepository.save(pdc);
        log.info("AR PDC id={} marked as DEPOSITED", id);
        return toDto(pdc);
    }

    @PreAuthorize("hasAuthority('AR_PDC_UPDATE')")
    public ArPdcDto clearCheque(Long id, Long fiscalPeriodId) {
        log.info("Clearing AR PDC id={}", id);
        ArPdcEntity pdc = findPdcById(id);

        if (pdc.getStatus() != ArPdcStatus.DEPOSITED) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DEPOSITED PDCs can be cleared");
        }

        // Create and post a receipt for this cheque
        CreateArReceiptRequest receiptReq = new CreateArReceiptRequest(
                pdc.getCustomer().getId(),
                fiscalPeriodId,
                pdc.getChequeDate(),
                pdc.getAmount(),
                ArReceiptMethod.CHEQUE,
                pdc.getBankName(),
                pdc.getChequeNumber(),
                pdc.getChequeDate(),
                pdc.getCurrencyCode(),
                BigDecimal.ONE,
                "PDC Clearance: " + pdc.getChequeNumber(),
                null
        );

        Long companyId = pdc.getCompany().getId();
        ArReceiptDto receiptDto = receiptService.createReceipt(receiptReq, companyId);

        // Immediately approve and post the receipt
        receiptService.approveReceipt(receiptDto.receiptId());
        receiptService.postReceipt(receiptDto.receiptId());

        // Link receipt to PDC and mark as cleared
        ArReceiptEntity receiptRef = entityManager.getReference(
                ArReceiptEntity.class, receiptDto.receiptId());
        pdc.setReceipt(receiptRef);
        pdc.setStatus(ArPdcStatus.CLEARED);
        pdc = pdcRepository.save(pdc);
        log.info("AR PDC id={} cleared, receipt id={} created", id, receiptDto.receiptId());
        return toDto(pdc);
    }

    @PreAuthorize("hasAuthority('AR_PDC_UPDATE')")
    public ArPdcDto bounceCheque(Long id) {
        log.info("Bouncing AR PDC id={}", id);
        ArPdcEntity pdc = findPdcById(id);

        if (pdc.getStatus() != ArPdcStatus.DEPOSITED) {
            throw new ErpException(ErrorCode.INVALID_STATE_TRANSITION,
                    "Only DEPOSITED PDCs can be bounced");
        }

        pdc.setStatus(ArPdcStatus.BOUNCED);
        pdc = pdcRepository.save(pdc);
        log.info("AR PDC id={} marked as BOUNCED", id);
        return toDto(pdc);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_PDC_VIEW')")
    public ArPdcDto getPdc(Long id) {
        return toDto(findPdcById(id));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_PDC_VIEW')")
    public PageResponse<ArPdcDto> getPdcs(Long companyId, ArPdcStatus status, Pageable pageable) {
        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        if (status != null) {
            return PageResponse.of(
                    pdcRepository.findByCompanyAndStatus(company, status, pageable)
                            .map(this::toDto));
        }
        return PageResponse.of(pdcRepository.findByCompany(company, pageable).map(this::toDto));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_PDC_VIEW')")
    public List<ArPdcDto> getMaturingCheques(Long companyId, LocalDate from, LocalDate to) {
        return pdcRepository.findMaturingCheques(companyId, from, to)
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private ArPdcEntity findPdcById(Long id) {
        return pdcRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ArPdc", id));
    }

    private ArPdcDto toDto(ArPdcEntity entity) {
        return new ArPdcDto(
                entity.getId(),
                entity.getCustomer().getId(),
                entity.getCustomer().getCustomerName(),
                entity.getChequeNumber(),
                entity.getBankName(),
                entity.getChequeDate(),
                entity.getAmount(),
                entity.getStatus().name()
        );
    }
}
