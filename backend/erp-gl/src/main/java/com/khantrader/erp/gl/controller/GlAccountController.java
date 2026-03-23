package com.khantrader.erp.gl.controller;

import com.khantrader.erp.gl.dto.CreateGlAccountRequest;
import com.khantrader.erp.gl.dto.GlAccountDto;
import com.khantrader.erp.gl.dto.UpdateGlAccountRequest;
import com.khantrader.erp.gl.entity.GlAccountBalanceEntity;
import com.khantrader.erp.gl.service.GlAccountBalanceService;
import com.khantrader.erp.gl.service.GlAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/gl")
@Tag(name = "General Ledger", description = "GL accounts, journals and reports")
@RequiredArgsConstructor
@Slf4j
public class GlAccountController {

    private final GlAccountService accountService;
    private final GlAccountBalanceService balanceService;

    @GetMapping("/accounts")
    @Operation(summary = "List GL accounts (paginated)")
    @PreAuthorize("hasAuthority('GL_ACCOUNT_VIEW')")
    public ResponseEntity<Page<GlAccountDto>> getAccounts(
            @RequestParam Long companyId,
            @PageableDefault(size = 50, sort = "accountCode") Pageable pageable) {
        return ResponseEntity.ok(accountService.getAccountsByCompany(companyId, pageable));
    }

    @PostMapping("/accounts")
    @Operation(summary = "Create a GL account")
    @PreAuthorize("hasAuthority('GL_ACCOUNT_CREATE')")
    public ResponseEntity<GlAccountDto> createAccount(
            @RequestParam Long companyId,
            @Valid @RequestBody CreateGlAccountRequest request) {
        GlAccountDto created = accountService.createAccount(request, companyId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/accounts/{id}")
    @Operation(summary = "Get a GL account by ID")
    @PreAuthorize("hasAuthority('GL_ACCOUNT_VIEW')")
    public ResponseEntity<GlAccountDto> getAccount(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getAccountById(id));
    }

    @PutMapping("/accounts/{id}")
    @Operation(summary = "Update a GL account")
    @PreAuthorize("hasAuthority('GL_ACCOUNT_UPDATE')")
    public ResponseEntity<GlAccountDto> updateAccount(
            @PathVariable Long id,
            @Valid @RequestBody UpdateGlAccountRequest request) {
        return ResponseEntity.ok(accountService.updateAccount(id, request));
    }

    @DeleteMapping("/accounts/{id}")
    @Operation(summary = "Soft-delete (deactivate) a GL account")
    @PreAuthorize("hasAuthority('GL_ACCOUNT_DELETE')")
    public ResponseEntity<Void> deactivateAccount(@PathVariable Long id) {
        accountService.deactivateAccount(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/accounts/tree")
    @Operation(summary = "Get hierarchical account tree for a company")
    @PreAuthorize("hasAuthority('GL_ACCOUNT_VIEW')")
    public ResponseEntity<List<GlAccountDto>> getAccountTree(@RequestParam Long companyId) {
        return ResponseEntity.ok(accountService.getAccountTree(companyId));
    }

    @GetMapping("/accounts/{id}/balance")
    @Operation(summary = "Get account balance for a specific fiscal period")
    @PreAuthorize("hasAuthority('GL_ACCOUNT_VIEW')")
    public ResponseEntity<GlAccountBalanceEntity> getAccountBalance(
            @PathVariable Long id,
            @RequestParam Long periodId,
            @RequestParam Long companyId) {
        return ResponseEntity.ok(balanceService.getAccountBalanceForCompany(companyId, id, periodId));
    }
}
