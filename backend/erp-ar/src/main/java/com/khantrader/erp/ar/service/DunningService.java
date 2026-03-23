package com.khantrader.erp.ar.service;

import com.khantrader.erp.ar.dto.CashProjectionRow;
import com.khantrader.erp.ar.dto.DunningLetterDto;
import com.khantrader.erp.ar.entity.*;
import com.khantrader.erp.ar.repository.*;
import com.khantrader.erp.core.dto.PageResponse;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.core.exception.EntityNotFoundException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service for dunning letter generation and cash flow projection in the AR module.
 *
 * <p>Dunning letters escalate automatically based on days overdue:
 * Level 1 = 7–29 days, Level 2 = 30–59 days, Level 3 = 60+ days.</p>
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class DunningService {

    private final ArDunningLetterRepository dunningLetterRepository;
    private final ArInvoiceRepository invoiceRepository;
    private final ArPdcRepository pdcRepository;
    private final CustomerRepository customerRepository;
    private final EntityManager entityManager;

    @PreAuthorize("hasAuthority('AR_DUNNING_GENERATE')")
    public List<DunningLetterDto> generateDunningLetters(Long companyId) {
        log.info("Generating dunning letters for company={}", companyId);
        LocalDate today = LocalDate.now();
        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);

        // Find overdue invoices (POSTED or PARTIALLY_RECEIVED, due < today)
        List<ArInvoiceEntity> overdueInvoices = invoiceRepository.findOverdueInvoices(companyId, today);

        if (overdueInvoices.isEmpty()) {
            log.info("No overdue invoices found for company={}", companyId);
            return List.of();
        }

        // Group by customer
        Map<Long, List<ArInvoiceEntity>> byCustomer = overdueInvoices.stream()
                .collect(Collectors.groupingBy(i -> i.getCustomer().getId()));

        String currentUser = getCurrentUsername();
        List<ArDunningLetterEntity> letters = new ArrayList<>();

        for (Map.Entry<Long, List<ArInvoiceEntity>> entry : byCustomer.entrySet()) {
            CustomerEntity customer = entry.getValue().get(0).getCustomer();
            List<ArInvoiceEntity> customerInvoices = entry.getValue();

            // Determine maximum dunning level across all overdue invoices for this customer
            DunningLevel maxLevel = DunningLevel.LEVEL_1;
            BigDecimal totalOverdue = BigDecimal.ZERO;
            List<Long> invoiceIds = new ArrayList<>();

            for (ArInvoiceEntity inv : customerInvoices) {
                long daysOverdue = ChronoUnit.DAYS.between(inv.getDueDate(), today);
                totalOverdue = totalOverdue.add(inv.getBalanceAmount());
                invoiceIds.add(inv.getId());

                DunningLevel level;
                if (daysOverdue >= 60) {
                    level = DunningLevel.LEVEL_3;
                } else if (daysOverdue >= 30) {
                    level = DunningLevel.LEVEL_2;
                } else {
                    level = DunningLevel.LEVEL_1;
                }

                if (level.ordinal() > maxLevel.ordinal()) {
                    maxLevel = level;
                }
            }

            String overdueIds = invoiceIds.stream()
                    .map(Object::toString)
                    .collect(Collectors.joining(","));

            ArDunningLetterEntity letter = ArDunningLetterEntity.builder()
                    .company(company)
                    .customer(customer)
                    .generatedDate(today)
                    .dunningLevel(maxLevel)
                    .totalOverdue(totalOverdue)
                    .overdueInvoiceIds(overdueIds)
                    .sentByEmail(false)
                    .generatedBy(currentUser)
                    .build();

            letters.add(dunningLetterRepository.save(letter));
        }

        log.info("Generated {} dunning letters for company={}", letters.size(), companyId);
        return letters.stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_DUNNING_VIEW')")
    public PageResponse<DunningLetterDto> getDunningLetters(Long companyId, Pageable pageable) {
        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);
        return PageResponse.of(dunningLetterRepository.findByCompany(company, pageable)
                .map(this::toDto));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_DUNNING_VIEW')")
    public DunningLetterDto getDunningLetter(Long id) {
        return toDto(findDunningLetterById(id));
    }

    @PreAuthorize("hasAuthority('AR_DUNNING_SEND')")
    public void markAsSent(Long id) {
        log.info("Marking dunning letter id={} as sent", id);
        ArDunningLetterEntity letter = findDunningLetterById(id);
        letter.setSentByEmail(true);
        letter.setEmailSentAt(Instant.now());
        dunningLetterRepository.save(letter);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_REPORT_VIEW')")
    public List<CashProjectionRow> getCashProjection(Long companyId, LocalDate from, LocalDate to) {
        List<CashProjectionRow> rows = new ArrayList<>();

        // PDC cheques maturing in the period
        pdcRepository.findMaturingCheques(companyId, from, to).forEach(pdc -> {
            rows.add(new CashProjectionRow(
                    pdc.getChequeDate(),
                    "PDC Cheque: " + pdc.getChequeNumber() + " - " + pdc.getBankName(),
                    pdc.getCustomer().getId(),
                    pdc.getCustomer().getCustomerName(),
                    pdc.getAmount(),
                    "PDC"
            ));
        });

        // Outstanding invoices due within the period
        invoiceRepository.findOutstandingInvoices(companyId).forEach(inv -> {
            if (inv.getDueDate() != null
                    && !inv.getDueDate().isBefore(from)
                    && !inv.getDueDate().isAfter(to)) {
                rows.add(new CashProjectionRow(
                        inv.getDueDate(),
                        "Invoice Due: " + inv.getInvoiceNumber(),
                        inv.getCustomer().getId(),
                        inv.getCustomer().getCustomerName(),
                        inv.getBalanceAmount(),
                        "INVOICE"
                ));
            }
        });

        rows.sort(Comparator.comparing(CashProjectionRow::expectedDate));
        return rows;
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private ArDunningLetterEntity findDunningLetterById(Long id) {
        return dunningLetterRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ArDunningLetter", id));
    }

    private DunningLetterDto toDto(ArDunningLetterEntity entity) {
        return new DunningLetterDto(
                entity.getId(),
                entity.getCustomer().getId(),
                entity.getCustomer().getCustomerName(),
                entity.getGeneratedDate(),
                entity.getDunningLevel(),
                entity.getTotalOverdue(),
                Boolean.TRUE.equals(entity.getSentByEmail()),
                entity.getEmailSentAt()
        );
    }

    private String getCurrentUsername() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }
}
