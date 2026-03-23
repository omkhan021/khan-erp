package com.khantrader.erp.gl.controller;

import com.khantrader.erp.gl.dto.CreateJournalRequest;
import com.khantrader.erp.gl.dto.GlJournalDto;
import com.khantrader.erp.gl.entity.GlJournalStatus;
import com.khantrader.erp.gl.entity.GlJournalType;
import com.khantrader.erp.gl.service.GlJournalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/gl")
@Tag(name = "General Ledger", description = "GL journals management")
@RequiredArgsConstructor
@Slf4j
public class GlJournalController {

    private final GlJournalService journalService;

    @GetMapping("/journals")
    @Operation(summary = "List journals — filterable by type, status and period")
    @PreAuthorize("hasAuthority('GL_JOURNAL_VIEW')")
    public ResponseEntity<Page<GlJournalDto>> getJournals(
            @RequestParam Long companyId,
            @RequestParam(required = false) GlJournalStatus status,
            @RequestParam(required = false) GlJournalType type,
            @PageableDefault(size = 20, sort = "journalDate") Pageable pageable) {
        return ResponseEntity.ok(journalService.getJournals(companyId, status, type, pageable));
    }

    @PostMapping("/journals")
    @Operation(summary = "Create a new journal in DRAFT status")
    @PreAuthorize("hasAuthority('GL_JOURNAL_CREATE')")
    public ResponseEntity<GlJournalDto> createJournal(
            @RequestParam Long companyId,
            @Valid @RequestBody CreateJournalRequest request) {
        GlJournalDto dto = journalService.createJournal(request, companyId);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @GetMapping("/journals/{id}")
    @Operation(summary = "Get a journal by ID")
    @PreAuthorize("hasAuthority('GL_JOURNAL_VIEW')")
    public ResponseEntity<GlJournalDto> getJournal(@PathVariable Long id) {
        return ResponseEntity.ok(journalService.getJournalById(id));
    }

    @PutMapping("/journals/{id}")
    @Operation(summary = "Update a DRAFT journal")
    @PreAuthorize("hasAuthority('GL_JOURNAL_UPDATE')")
    public ResponseEntity<GlJournalDto> updateJournal(
            @PathVariable Long id,
            @RequestParam Long companyId,
            @Valid @RequestBody CreateJournalRequest request) {
        // Void existing draft and create a replacement (simplest safe approach)
        journalService.voidJournal(id, "Replaced by update");
        GlJournalDto dto = journalService.createJournal(request, companyId);
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/journals/{id}/submit")
    @Operation(summary = "Submit a DRAFT journal for approval")
    @PreAuthorize("hasAuthority('GL_JOURNAL_SUBMIT')")
    public ResponseEntity<GlJournalDto> submitJournal(@PathVariable Long id) {
        return ResponseEntity.ok(journalService.submitJournal(id));
    }

    @PostMapping("/journals/{id}/approve")
    @Operation(summary = "Approve a SUBMITTED journal")
    @PreAuthorize("hasAuthority('GL_JOURNAL_APPROVE')")
    public ResponseEntity<GlJournalDto> approveJournal(@PathVariable Long id) {
        return ResponseEntity.ok(journalService.approveJournal(id));
    }

    @PostMapping("/journals/{id}/post")
    @Operation(summary = "Post an APPROVED journal to the ledger")
    @PreAuthorize("hasAuthority('GL_JOURNAL_POST')")
    public ResponseEntity<GlJournalDto> postJournal(@PathVariable Long id) {
        return ResponseEntity.ok(journalService.postJournal(id));
    }

    @PostMapping("/journals/{id}/reverse")
    @Operation(summary = "Create a reversing journal for a POSTED journal")
    @PreAuthorize("hasAuthority('GL_JOURNAL_REVERSE')")
    public ResponseEntity<GlJournalDto> reverseJournal(
            @PathVariable Long id,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reverseDate) {
        return ResponseEntity.ok(journalService.reverseJournal(id, reverseDate));
    }

    @PostMapping("/journals/{id}/void")
    @Operation(summary = "Void an unposted journal")
    @PreAuthorize("hasAuthority('GL_JOURNAL_VOID')")
    public ResponseEntity<GlJournalDto> voidJournal(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.getOrDefault("reason", "Voided by user") : "Voided by user";
        return ResponseEntity.ok(journalService.voidJournal(id, reason));
    }

    @GetMapping("/journals/{id}/audit-trail")
    @Operation(summary = "Get audit trail for a journal")
    @PreAuthorize("hasAuthority('GL_JOURNAL_VIEW')")
    public ResponseEntity<GlJournalDto> getAuditTrail(@PathVariable Long id) {
        // Full audit trail would query an audit log table; here we return the journal
        // with all lifecycle timestamps populated.
        return ResponseEntity.ok(journalService.getJournalById(id));
    }
}
