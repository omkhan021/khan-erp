package com.khantrader.erp.ap.controller;

import com.khantrader.erp.ap.dto.ApSupplierLedgerEntry;
import com.khantrader.erp.ap.dto.CreateSupplierRequest;
import com.khantrader.erp.ap.dto.SupplierDto;
import com.khantrader.erp.ap.dto.UpdateSupplierRequest;
import com.khantrader.erp.ap.service.SupplierService;
import com.khantrader.erp.core.dto.ApiResponse;
import com.khantrader.erp.core.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * REST controller for AP supplier (vendor) master data management.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/ap/suppliers")
@RequiredArgsConstructor
@Tag(name = "AP - Suppliers", description = "Vendor master data management for Accounts Payable")
public class SupplierController {

    private final SupplierService supplierService;

    @GetMapping
    @Operation(summary = "List suppliers with optional search filter")
    @PreAuthorize("hasAuthority('AP_SUPPLIER_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<SupplierDto>>> getSuppliers(
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId,
            @Parameter(description = "Optional search term — matches supplier name or code")
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "supplierName") Pageable pageable) {

        PageResponse<SupplierDto> page = supplierService.getSuppliers(companyId, search, pageable);
        return ResponseEntity.ok(ApiResponse.success("Suppliers retrieved", page));
    }

    @PostMapping
    @Operation(summary = "Create a new supplier")
    @PreAuthorize("hasAuthority('AP_SUPPLIER_CREATE')")
    public ResponseEntity<ApiResponse<SupplierDto>> createSupplier(
            @Valid @RequestBody CreateSupplierRequest req,
            @Parameter(description = "Company ID", required = true)
            @RequestParam Long companyId) {

        SupplierDto dto = supplierService.createSupplier(req, companyId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Supplier created", dto));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a supplier by ID")
    @PreAuthorize("hasAuthority('AP_SUPPLIER_VIEW')")
    public ResponseEntity<ApiResponse<SupplierDto>> getSupplier(
            @Parameter(description = "Supplier ID", required = true)
            @PathVariable Long id) {

        return ResponseEntity.ok(ApiResponse.success("Supplier retrieved", supplierService.getSupplier(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a supplier")
    @PreAuthorize("hasAuthority('AP_SUPPLIER_EDIT')")
    public ResponseEntity<ApiResponse<SupplierDto>> updateSupplier(
            @Parameter(description = "Supplier ID", required = true)
            @PathVariable Long id,
            @Valid @RequestBody UpdateSupplierRequest req) {

        SupplierDto dto = supplierService.updateSupplier(id, req);
        return ResponseEntity.ok(ApiResponse.success("Supplier updated", dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate (soft-delete) a supplier")
    @PreAuthorize("hasAuthority('AP_SUPPLIER_DELETE')")
    public ResponseEntity<ApiResponse<Void>> deactivateSupplier(
            @Parameter(description = "Supplier ID", required = true)
            @PathVariable Long id) {

        supplierService.deactivateSupplier(id);
        return ResponseEntity.ok(ApiResponse.success("Supplier deactivated"));
    }

    @GetMapping("/{id}/ledger")
    @Operation(summary = "Get supplier ledger entries within a date range")
    @PreAuthorize("hasAuthority('AP_SUPPLIER_VIEW')")
    public ResponseEntity<ApiResponse<List<ApSupplierLedgerEntry>>> getLedger(
            @Parameter(description = "Supplier ID", required = true)
            @PathVariable Long id,
            @Parameter(description = "Start date (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "End date (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        List<ApSupplierLedgerEntry> ledger = supplierService.getSupplierLedger(id, from, to);
        return ResponseEntity.ok(ApiResponse.success("Supplier ledger retrieved", ledger));
    }

    @GetMapping("/{id}/balance")
    @Operation(summary = "Get a supplier's current outstanding balance")
    @PreAuthorize("hasAuthority('AP_SUPPLIER_VIEW')")
    public ResponseEntity<ApiResponse<BigDecimal>> getBalance(
            @Parameter(description = "Supplier ID", required = true)
            @PathVariable Long id) {

        // Balance is the sum of balanceAmount from open invoices.
        // Derived via ledger: net credit - net debit for all time.
        List<ApSupplierLedgerEntry> allEntries = supplierService.getSupplierLedger(
                id, LocalDate.of(2000, 1, 1), LocalDate.now());
        BigDecimal balance = allEntries.isEmpty()
                ? BigDecimal.ZERO
                : allEntries.get(allEntries.size() - 1).balance();
        return ResponseEntity.ok(ApiResponse.success("Supplier balance retrieved", balance));
    }
}
