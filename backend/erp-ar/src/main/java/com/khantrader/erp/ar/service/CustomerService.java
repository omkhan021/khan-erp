package com.khantrader.erp.ar.service;

import com.khantrader.erp.ar.dto.*;
import com.khantrader.erp.ar.entity.ArInvoiceStatus;
import com.khantrader.erp.ar.entity.CustomerEntity;
import com.khantrader.erp.ar.mapper.CustomerMapper;
import com.khantrader.erp.ar.repository.ArInvoiceRepository;
import com.khantrader.erp.ar.repository.ArReceiptRepository;
import com.khantrader.erp.ar.repository.CustomerRepository;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for customer master data management in the Accounts Receivable module.
 *
 * <p>Handles customer CRUD, ledger queries, statement generation, and credit-limit
 * enforcement.</p>
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;
    private final ArInvoiceRepository arInvoiceRepository;
    private final ArReceiptRepository arReceiptRepository;
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_CUSTOMER_VIEW')")
    public PageResponse<CustomerDto> getCustomers(Long companyId, String search, Pageable pageable) {
        Page<CustomerEntity> page;
        if (search != null && !search.isBlank()) {
            page = customerRepository.searchByName(companyId, search, pageable);
        } else {
            page = customerRepository.findByCompanyIdAndActive(companyId, true, pageable);
        }
        return PageResponse.of(page.map(customerMapper::toDto));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_CUSTOMER_VIEW')")
    public CustomerDto getCustomer(Long id) {
        return customerMapper.toDto(findCustomerById(id));
    }

    @PreAuthorize("hasAuthority('AR_CUSTOMER_CREATE')")
    public CustomerDto createCustomer(CreateCustomerRequest req, Long companyId) {
        log.info("Creating customer code='{}' for company={}", req.customerCode(), companyId);

        CompanyEntity company = entityManager.getReference(CompanyEntity.class, companyId);

        if (customerRepository.findByCompanyIdAndCustomerCode(companyId, req.customerCode())
                .isPresent()) {
            throw new ErpException(ErrorCode.DUPLICATE_ENTRY,
                    "Customer with code '" + req.customerCode() + "' already exists for this company",
                    "customerCode");
        }

        GlAccountEntity arControlAccount = null;
        if (req.arControlAccountId() != null) {
            arControlAccount = entityManager.getReference(GlAccountEntity.class, req.arControlAccountId());
        }

        CustomerEntity customer = CustomerEntity.builder()
                .company(company)
                .customerCode(req.customerCode())
                .customerName(req.customerName())
                .contactPerson(req.contactPerson())
                .phone(req.phone())
                .email(req.email())
                .addressLine1(req.addressLine1())
                .addressLine2(req.addressLine2())
                .city(req.city())
                .state(req.state())
                .country(req.country())
                .ntnNo(req.ntnNo())
                .strNo(req.strNo())
                .paymentTerms(req.paymentTerms() != null ? req.paymentTerms() : "NET30")
                .currencyCode(req.currencyCode())
                .arControlAccount(arControlAccount)
                .creditLimit(req.creditLimit())
                .creditDays(req.creditDays() != null ? req.creditDays() : 30)
                .notes(req.notes())
                .build();

        customer = customerRepository.save(customer);
        log.info("Customer created: id={}, code='{}'", customer.getId(), customer.getCustomerCode());
        return customerMapper.toDto(customer);
    }

    @PreAuthorize("hasAuthority('AR_CUSTOMER_UPDATE')")
    public CustomerDto updateCustomer(Long id, UpdateCustomerRequest req) {
        log.info("Updating customer id={}", id);
        CustomerEntity customer = findCustomerById(id);

        if (req.customerName() != null) customer.setCustomerName(req.customerName());
        if (req.contactPerson() != null) customer.setContactPerson(req.contactPerson());
        if (req.phone() != null) customer.setPhone(req.phone());
        if (req.email() != null) customer.setEmail(req.email());
        if (req.addressLine1() != null) customer.setAddressLine1(req.addressLine1());
        if (req.addressLine2() != null) customer.setAddressLine2(req.addressLine2());
        if (req.city() != null) customer.setCity(req.city());
        if (req.state() != null) customer.setState(req.state());
        if (req.country() != null) customer.setCountry(req.country());
        if (req.paymentTerms() != null) customer.setPaymentTerms(req.paymentTerms());
        if (req.creditLimit() != null) customer.setCreditLimit(req.creditLimit());
        if (req.creditDays() != null) customer.setCreditDays(req.creditDays());
        if (req.notes() != null) customer.setNotes(req.notes());

        customer = customerRepository.save(customer);
        return customerMapper.toDto(customer);
    }

    @PreAuthorize("hasAuthority('AR_CUSTOMER_UPDATE')")
    public void deactivateCustomer(Long id) {
        log.info("Deactivating customer id={}", id);
        CustomerEntity customer = findCustomerById(id);

        List<ArInvoiceStatus> openStatuses = List.of(
                ArInvoiceStatus.DRAFT,
                ArInvoiceStatus.SUBMITTED,
                ArInvoiceStatus.APPROVED,
                ArInvoiceStatus.POSTED,
                ArInvoiceStatus.PARTIALLY_RECEIVED
        );

        boolean hasOpenInvoices = arInvoiceRepository.existsByCustomerIdAndStatusIn(
                customer.getId(), openStatuses);
        if (hasOpenInvoices) {
            throw new ValidationException("Cannot deactivate customer with open invoices");
        }

        customer.setActive(false);
        customerRepository.save(customer);
        log.info("Customer id={} deactivated", id);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_CUSTOMER_VIEW')")
    public List<CustomerLedgerEntry> getCustomerLedger(Long customerId, LocalDate from, LocalDate to) {
        findCustomerById(customerId); // validate existence

        List<CustomerLedgerEntry> ledger = new ArrayList<>();

        // Load invoices in date range — these are debits (customer owes us)
        arInvoiceRepository.findByCustomerAndDateRange(customerId, from, to).forEach(inv -> {
            ledger.add(new CustomerLedgerEntry(
                    inv.getInvoiceDate(),
                    "Invoice" + (inv.getDescription() != null ? ": " + inv.getDescription() : ""),
                    inv.getInvoiceNumber(),
                    inv.getNetAmount(),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO // recalculated below
            ));
        });

        // Load receipts in date range — these are credits (customer paid us)
        arReceiptRepository.findByCustomerAndDateRange(customerId, from, to).forEach(rct -> {
            if ("POSTED".equals(rct.getStatus())) {
                ledger.add(new CustomerLedgerEntry(
                        rct.getReceiptDate(),
                        "Receipt" + (rct.getDescription() != null ? ": " + rct.getDescription() : ""),
                        rct.getReceiptNumber(),
                        BigDecimal.ZERO,
                        rct.getAmount(),
                        BigDecimal.ZERO // recalculated below
                ));
            }
        });

        // Sort by date, then compute running balance
        ledger.sort((a, b) -> a.date().compareTo(b.date()));

        List<CustomerLedgerEntry> result = new ArrayList<>();
        BigDecimal balance = BigDecimal.ZERO;
        for (CustomerLedgerEntry entry : ledger) {
            // Debit increases balance (customer owes more); credit decreases it
            balance = balance.add(entry.debit()).subtract(entry.credit());
            result.add(new CustomerLedgerEntry(
                    entry.date(), entry.description(), entry.reference(),
                    entry.debit(), entry.credit(), balance));
        }

        return result;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('AR_CUSTOMER_VIEW')")
    public CustomerStatementDto getCustomerStatement(Long customerId, LocalDate from, LocalDate to) {
        CustomerEntity customer = findCustomerById(customerId);
        CustomerDto customerDto = customerMapper.toDto(customer);

        List<CustomerLedgerEntry> transactions = getCustomerLedger(customerId, from, to);

        // Opening balance: sum of all posted invoices minus receipts before 'from'
        BigDecimal openingBalance = calculateOpeningBalance(customerId, from);

        BigDecimal closingBalance = openingBalance;
        for (CustomerLedgerEntry entry : transactions) {
            closingBalance = closingBalance.add(entry.debit()).subtract(entry.credit());
        }

        return new CustomerStatementDto(customerDto, from, to, openingBalance, transactions,
                closingBalance);
    }

    @PreAuthorize("hasAuthority('AR_INVOICE_CREATE')")
    public void checkCreditLimit(Long customerId, BigDecimal newAmount) {
        CustomerEntity customer = findCustomerById(customerId);
        if (customer.getCreditLimit() == null) {
            return; // no credit limit set
        }

        BigDecimal outstanding = arInvoiceRepository.findOpenInvoicesByCustomer(customerId)
                .stream()
                .map(inv -> inv.getBalanceAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExposure = outstanding.add(newAmount);
        if (totalExposure.compareTo(customer.getCreditLimit()) > 0) {
            throw new ValidationException("creditLimit",
                    "Credit limit of " + customer.getCreditLimit() + " would be exceeded. " +
                    "Current outstanding: " + outstanding + ", new amount: " + newAmount);
        }
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private CustomerEntity findCustomerById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Customer", id));
    }

    private BigDecimal calculateOpeningBalance(Long customerId, LocalDate from) {
        // Invoices before 'from': debit side
        BigDecimal invoicesBefore = arInvoiceRepository
                .findByCustomerAndDateRange(customerId, LocalDate.of(2000, 1, 1), from.minusDays(1))
                .stream()
                .filter(i -> i.getStatus() != ArInvoiceStatus.CANCELLED
                          && i.getStatus() != ArInvoiceStatus.DRAFT)
                .map(i -> i.getNetAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Receipts before 'from': credit side
        BigDecimal receiptsBefore = arReceiptRepository
                .findByCustomerAndDateRange(customerId, LocalDate.of(2000, 1, 1), from.minusDays(1))
                .stream()
                .filter(r -> "POSTED".equals(r.getStatus()))
                .map(r -> r.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return invoicesBefore.subtract(receiptsBefore);
    }

    private String getCurrentUsername() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }
}
