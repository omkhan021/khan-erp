package com.khantrader.erp.ar.controller;

import com.khantrader.erp.ar.dto.*;
import com.khantrader.erp.ar.entity.ArInvoiceStatus;
import com.khantrader.erp.ar.service.ArInvoiceService;
import com.khantrader.erp.ar.service.CustomerService;
import com.khantrader.erp.core.dto.ApiResponse;
import com.khantrader.erp.core.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * REST controller for customer master data management in the AR module.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ar/customers")
@Tag(name = "AR - Customers", description = "Customer master data management")
public class CustomerController {

    private final CustomerService customerService;
    private final ArInvoiceService invoiceService;

    @GetMapping
    @Operation(summary = "List customers with optional search filter")
    @PreAuthorize("hasAuthority('AR_CUSTOMER_VIEW')")
    public ApiResponse<PageResponse<CustomerDto>> getCustomers(
            @RequestParam Long companyId,
            @RequestParam(required = false) String search,
            Pageable pageable) {
        return ApiResponse.success("Customers retrieved",
                customerService.getCustomers(companyId, search, pageable));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new customer")
    @PreAuthorize("hasAuthority('AR_CUSTOMER_CREATE')")
    public ApiResponse<CustomerDto> createCustomer(
            @RequestParam Long companyId,
            @Valid @RequestBody CreateCustomerRequest request) {
        return ApiResponse.success("Customer created",
                customerService.createCustomer(request, companyId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get customer by ID")
    @PreAuthorize("hasAuthority('AR_CUSTOMER_VIEW')")
    public ApiResponse<CustomerDto> getCustomer(@PathVariable Long id) {
        return ApiResponse.success("Customer retrieved", customerService.getCustomer(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update customer details")
    @PreAuthorize("hasAuthority('AR_CUSTOMER_UPDATE')")
    public ApiResponse<CustomerDto> updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCustomerRequest request) {
        return ApiResponse.success("Customer updated", customerService.updateCustomer(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate a customer (soft delete)")
    @PreAuthorize("hasAuthority('AR_CUSTOMER_UPDATE')")
    public ApiResponse<Void> deactivateCustomer(@PathVariable Long id) {
        customerService.deactivateCustomer(id);
        return ApiResponse.success("Customer deactivated");
    }

    @GetMapping("/{id}/ledger")
    @Operation(summary = "Get customer ledger entries within a date range")
    @PreAuthorize("hasAuthority('AR_CUSTOMER_VIEW')")
    public ApiResponse<List<CustomerLedgerEntry>> getCustomerLedger(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ApiResponse.success("Customer ledger retrieved",
                customerService.getCustomerLedger(id, from, to));
    }

    @GetMapping("/{id}/statement")
    @Operation(summary = "Get customer account statement")
    @PreAuthorize("hasAuthority('AR_CUSTOMER_VIEW')")
    public ApiResponse<CustomerStatementDto> getCustomerStatement(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ApiResponse.success("Customer statement retrieved",
                customerService.getCustomerStatement(id, from, to));
    }

    @GetMapping("/{id}/balance")
    @Operation(summary = "Get current outstanding balance for a customer")
    @PreAuthorize("hasAuthority('AR_CUSTOMER_VIEW')")
    public ApiResponse<BigDecimal> getCustomerBalance(
            @PathVariable Long id,
            @RequestParam Long companyId) {
        List<ArInvoiceSummaryDto> openInvoices = invoiceService.getInvoices(
                companyId, ArInvoiceStatus.POSTED, id, Pageable.unpaged()).content();
        BigDecimal balance = openInvoices.stream()
                .map(ArInvoiceSummaryDto::balanceAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return ApiResponse.success("Customer balance retrieved", balance);
    }

    @GetMapping("/{id}/open-invoices")
    @Operation(summary = "List open (unpaid) invoices for a customer")
    @PreAuthorize("hasAuthority('AR_CUSTOMER_VIEW')")
    public ApiResponse<PageResponse<ArInvoiceSummaryDto>> getOpenInvoices(
            @PathVariable Long id,
            @RequestParam Long companyId,
            Pageable pageable) {
        return ApiResponse.success("Open invoices retrieved",
                invoiceService.getInvoices(companyId, ArInvoiceStatus.POSTED, id, pageable));
    }
}
