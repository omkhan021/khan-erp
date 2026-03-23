package com.khantrader.erp.ar.controller;

import com.khantrader.erp.ar.dto.DunningLetterDto;
import com.khantrader.erp.ar.service.DunningService;
import com.khantrader.erp.core.dto.ApiResponse;
import com.khantrader.erp.core.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for AR dunning letter generation and management.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ar/dunning")
@Tag(name = "AR - Dunning", description = "Overdue customer dunning letter generation and tracking")
public class DunningController {

    private final DunningService dunningService;

    @PostMapping("/generate")
    @Operation(summary = "Generate dunning letters for overdue customers")
    @PreAuthorize("hasAuthority('AR_DUNNING_GENERATE')")
    public ApiResponse<List<DunningLetterDto>> generateDunningLetters(
            @RequestParam Long companyId) {
        return ApiResponse.success("Dunning letters generated",
                dunningService.generateDunningLetters(companyId));
    }

    @GetMapping
    @Operation(summary = "List dunning letters for a company")
    @PreAuthorize("hasAuthority('AR_DUNNING_VIEW')")
    public ApiResponse<PageResponse<DunningLetterDto>> getDunningLetters(
            @RequestParam Long companyId,
            Pageable pageable) {
        return ApiResponse.success("Dunning letters retrieved",
                dunningService.getDunningLetters(companyId, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get dunning letter by ID")
    @PreAuthorize("hasAuthority('AR_DUNNING_VIEW')")
    public ApiResponse<DunningLetterDto> getDunningLetter(@PathVariable Long id) {
        return ApiResponse.success("Dunning letter retrieved", dunningService.getDunningLetter(id));
    }

    @PostMapping("/{id}/send")
    @Operation(summary = "Mark dunning letter as sent by email")
    @PreAuthorize("hasAuthority('AR_DUNNING_SEND')")
    public ApiResponse<Void> markAsSent(@PathVariable Long id) {
        dunningService.markAsSent(id);
        return ApiResponse.success("Dunning letter marked as sent");
    }
}
