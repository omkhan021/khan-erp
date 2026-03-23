package com.khantrader.erp.ap.service;

import com.khantrader.erp.ap.dto.*;
import com.khantrader.erp.ap.entity.ApInvoiceStatus;
import com.khantrader.erp.ap.entity.SupplierEntity;
import com.khantrader.erp.ap.mapper.SupplierMapper;
import com.khantrader.erp.ap.repository.ApInvoiceRepository;
import com.khantrader.erp.ap.repository.ApPaymentRepository;
import com.khantrader.erp.ap.repository.SupplierRepository;
import com.khantrader.erp.core.dto.PageResponse;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.core.exception.EntityNotFoundException;
import com.khantrader.erp.core.exception.ErpException;
import com.khantrader.erp.core.exception.ErrorCode;
import com.khantrader.erp.core.exception.ValidationException;
import com.khantrader.erp.gl.entity.GlAccountEntity;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for supplier (vendor) master data management.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final ApInvoiceRepository apInvoiceRepository;
    private final ApPaymentRepository apPaymentRepository;
    private final SupplierMapper supplierMapper;
    private final EntityManager entityManager;

    @Transactional
    @PreAuthorize("hasAuthority('AP_SUPPLIER_CREATE')")
    public SupplierDto createSupplier(CreateSupplierRequest request, Long companyId) {
        log.info("Creating supplier with code='{}' for company={}", request.supplierCode(), companyId);

        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);

        if (supplierRepository.existsByCompanyAndSupplierCode(company, request.supplierCode())) {
            throw new ErpException(ErrorCode.DUPLICATE_ENTRY,
                    "Supplier with code '" + request.supplierCode() + "' already exists for this company",
                    "supplierCode");
        }

        GlAccountEntity apControlAccount = null;
        if (request.apControlAccountId() != null) {
            apControlAccount = entityManager.getReference(GlAccountEntity.class, request.apControlAccountId());
        }

        SupplierEntity supplier = SupplierEntity.builder()
                .company(company)
                .supplierCode(request.supplierCode())
                .supplierName(request.supplierName())
                .contactPerson(request.contactPerson())
                .phone(request.phone())
                .email(request.email())
                .addressLine1(request.addressLine1())
                .addressLine2(request.addressLine2())
                .city(request.city())
                .state(request.state())
                .country(request.country())
                .ntnNo(request.ntnNo())
                .strNo(request.strNo())
                .paymentTerms(request.paymentTerms() != null ? request.paymentTerms() : "NET30")
                .currencyCode(request.currencyCode())
                .apControlAccount(apControlAccount)
                .creditLimit(request.creditLimit())
                .isWithholdingAgent(request.isWithholdingAgent() != null ? request.isWithholdingAgent() : false)
                .notes(request.notes())
                .build();

        supplier = supplierRepository.save(supplier);
        log.info("Supplier created: id={}, code='{}'", supplier.getId(), supplier.getSupplierCode());
        return supplierMapper.toDto(supplier);
    }

    @Transactional
    @PreAuthorize("hasAuthority('AP_SUPPLIER_UPDATE')")
    public SupplierDto updateSupplier(Long id, UpdateSupplierRequest request) {
        log.info("Updating supplier id={}", id);
        SupplierEntity supplier = findSupplierById(id);

        if (request.supplierName() != null) supplier.setSupplierName(request.supplierName());
        if (request.contactPerson() != null) supplier.setContactPerson(request.contactPerson());
        if (request.phone() != null) supplier.setPhone(request.phone());
        if (request.email() != null) supplier.setEmail(request.email());
        if (request.addressLine1() != null) supplier.setAddressLine1(request.addressLine1());
        if (request.addressLine2() != null) supplier.setAddressLine2(request.addressLine2());
        if (request.city() != null) supplier.setCity(request.city());
        if (request.state() != null) supplier.setState(request.state());
        if (request.country() != null) supplier.setCountry(request.country());
        if (request.ntnNo() != null) supplier.setNtnNo(request.ntnNo());
        if (request.strNo() != null) supplier.setStrNo(request.strNo());
        if (request.paymentTerms() != null) supplier.setPaymentTerms(request.paymentTerms());
        if (request.currencyCode() != null) supplier.setCurrencyCode(request.currencyCode());
        if (request.creditLimit() != null) supplier.setCreditLimit(request.creditLimit());
        if (request.isWithholdingAgent() != null) supplier.setIsWithholdingAgent(request.isWithholdingAgent());
        if (request.notes() != null) supplier.setNotes(request.notes());
        if (request.apControlAccountId() != null) {
            supplier.setApControlAccount(
                    entityManager.getReference(GlAccountEntity.class, request.apControlAccountId()));
        }

        supplier = supplierRepository.save(supplier);
        return supplierMapper.toDto(supplier);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AP_SUPPLIER_VIEW')")
    public SupplierDto getSupplier(Long id) {
        return supplierMapper.toDto(findSupplierById(id));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AP_SUPPLIER_VIEW')")
    public PageResponse<SupplierDto> getSuppliers(Long companyId, String search, Pageable pageable) {
        Page<SupplierEntity> page = supplierRepository.searchByName(companyId, search, pageable);
        return PageResponse.of(page.map(supplierMapper::toDto));
    }

    @Transactional
    @PreAuthorize("hasAuthority('AP_SUPPLIER_UPDATE')")
    public void deactivateSupplier(Long id) {
        log.info("Deactivating supplier id={}", id);
        SupplierEntity supplier = findSupplierById(id);

        List<ApInvoiceStatus> openStatuses = List.of(
                ApInvoiceStatus.DRAFT,
                ApInvoiceStatus.SUBMITTED,
                ApInvoiceStatus.APPROVED,
                ApInvoiceStatus.POSTED,
                ApInvoiceStatus.PARTIALLY_PAID
        );

        boolean hasOpenInvoices = apInvoiceRepository.existsByCompanyAndSupplierAndStatusIn(
                supplier.getCompany(), supplier, openStatuses);
        if (hasOpenInvoices) {
            throw new ValidationException("Cannot deactivate supplier with open invoices");
        }

        supplier.setActive(false);
        supplierRepository.save(supplier);
        log.info("Supplier id={} deactivated", id);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AP_SUPPLIER_VIEW')")
    public List<ApSupplierLedgerEntry> getSupplierLedger(Long supplierId, LocalDate from, LocalDate to) {
        SupplierEntity supplier = findSupplierById(supplierId);

        List<ApSupplierLedgerEntry> ledger = new ArrayList<>();
        BigDecimal runningBalance = BigDecimal.ZERO;

        // Load invoices in date range and build ledger entries
        apInvoiceRepository.findBySupplierAndDateRange(supplierId, from, to).forEach(inv -> {
            ledger.add(new ApSupplierLedgerEntry(
                    inv.getInvoiceDate(),
                    "Invoice: " + (inv.getDescription() != null ? inv.getDescription() : ""),
                    inv.getInvoiceNumber(),
                    "INVOICE",
                    BigDecimal.ZERO,
                    inv.getNetAmount(),
                    BigDecimal.ZERO // balance calculated below
            ));
        });

        // Load payments in date range
        apPaymentRepository.findByCompanyAndDateRange(supplier.getCompany().getId(), from, to)
                .stream()
                .filter(p -> p.getSupplier().getId().equals(supplierId))
                .forEach(pmt -> {
                    ledger.add(new ApSupplierLedgerEntry(
                            pmt.getPaymentDate(),
                            "Payment: " + (pmt.getDescription() != null ? pmt.getDescription() : ""),
                            pmt.getPaymentNumber(),
                            "PAYMENT",
                            pmt.getAmount(),
                            BigDecimal.ZERO,
                            BigDecimal.ZERO // calculated below
                    ));
                });

        // Sort by date then compute running balance
        ledger.sort((a, b) -> a.date().compareTo(b.date()));

        List<ApSupplierLedgerEntry> result = new ArrayList<>();
        BigDecimal balance = BigDecimal.ZERO;
        for (ApSupplierLedgerEntry entry : ledger) {
            // Credit = invoice (we owe supplier), Debit = payment (we pay supplier)
            balance = balance.add(entry.credit()).subtract(entry.debit());
            result.add(new ApSupplierLedgerEntry(
                    entry.date(), entry.description(), entry.reference(),
                    entry.transactionType(), entry.debit(), entry.credit(), balance));
        }

        return result;
    }

    private SupplierEntity findSupplierById(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Supplier", id));
    }
}
