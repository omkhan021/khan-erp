package com.khantrader.erp.gl.service;

import com.khantrader.erp.gl.dto.GlJournalDto;
import com.khantrader.erp.gl.entity.*;
import com.khantrader.erp.gl.exception.FiscalPeriodClosedException;
import com.khantrader.erp.gl.exception.InvalidJournalStatusException;
import com.khantrader.erp.gl.exception.JournalNotBalancedException;
import com.khantrader.erp.gl.mapper.GlJournalMapper;
import com.khantrader.erp.gl.repository.GlAccountRepository;
import com.khantrader.erp.gl.repository.GlJournalRepository;
import com.khantrader.erp.gl.repository.GlRecurringJournalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("GlJournalService Unit Tests")
class GlJournalServiceTest {

    @Mock
    private GlJournalRepository journalRepository;

    @Mock
    private GlAccountRepository accountRepository;

    @Mock
    private GlRecurringJournalRepository recurringJournalRepository;

    @Mock
    private GlAccountBalanceService balanceService;

    @Mock
    private FiscalPeriodService fiscalPeriodService;

    @Mock
    private GlJournalMapper journalMapper;

    @InjectMocks
    private GlJournalService journalService;

    private GlAccountEntity debitAccount;
    private GlAccountEntity creditAccount;

    @BeforeEach
    void setUp() {
        debitAccount = GlAccountEntity.builder()
                .accountCode("1000")
                .accountName("Cash")
                .accountType(GlAccountType.ASSET)
                .normalBalance(GlNormalBalance.DEBIT)
                .isHeader(false)
                .allowDirectPosting(true)
                .companyId(1L)
                .build();
        setId(debitAccount, 10L);

        creditAccount = GlAccountEntity.builder()
                .accountCode("4000")
                .accountName("Revenue")
                .accountType(GlAccountType.REVENUE)
                .normalBalance(GlNormalBalance.CREDIT)
                .isHeader(false)
                .allowDirectPosting(true)
                .companyId(1L)
                .build();
        setId(creditAccount, 20L);
    }

    // ---------------------------------------------------------------- postJournal

    @Test
    @DisplayName("testPostJournal_validJournal_success — APPROVED journal with balanced lines posts successfully")
    void testPostJournal_validJournal_success() {
        // Given: an APPROVED, balanced journal
        GlJournalEntity journal = buildApprovedJournal(
                new BigDecimal("1000.00"), BigDecimal.ZERO,  // debit line
                BigDecimal.ZERO, new BigDecimal("1000.00")); // credit line

        when(journalRepository.findById(1L)).thenReturn(Optional.of(journal));
        doNothing().when(fiscalPeriodService).validatePeriodOpen(anyLong());
        when(journalRepository.save(any(GlJournalEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        doNothing().when(balanceService).updateBalances(any());

        GlJournalDto expectedDto = buildJournalDto(GlJournalStatus.POSTED);
        when(journalMapper.toDto(any(GlJournalEntity.class))).thenReturn(expectedDto);

        // When
        GlJournalDto result = journalService.postJournal(1L);

        // Then
        assertThat(result.status()).isEqualTo(GlJournalStatus.POSTED);
        verify(balanceService).updateBalances(any(GlJournalEntity.class));

        ArgumentCaptor<GlJournalEntity> captor = ArgumentCaptor.forClass(GlJournalEntity.class);
        verify(journalRepository).save(captor.capture());
        GlJournalEntity saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(GlJournalStatus.POSTED);
        assertThat(saved.getPostedAt()).isNotNull();
        assertThat(saved.getPostingDate()).isNotNull();
    }

    @Test
    @DisplayName("testPostJournal_unbalanced_throwsException — debit != credit throws JournalNotBalancedException")
    void testPostJournal_unbalanced_throwsException() {
        // Given: journal where debit (1500) != credit (1000)
        GlJournalEntity journal = buildApprovedJournal(
                new BigDecimal("1500.00"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1000.00"));

        when(journalRepository.findById(1L)).thenReturn(Optional.of(journal));
        doNothing().when(fiscalPeriodService).validatePeriodOpen(anyLong());

        // When / Then
        assertThatThrownBy(() -> journalService.postJournal(1L))
                .isInstanceOf(JournalNotBalancedException.class)
                .hasMessageContaining("1500")
                .hasMessageContaining("1000");

        verify(balanceService, never()).updateBalances(any());
        verify(journalRepository, never()).save(any());
    }

    @Test
    @DisplayName("testPostJournal_periodClosed_throwsException — posting to closed period throws FiscalPeriodClosedException")
    void testPostJournal_periodClosed_throwsException() {
        // Given: a balanced, approved journal but period is CLOSED
        GlJournalEntity journal = buildApprovedJournal(
                new BigDecimal("500.00"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("500.00"));

        when(journalRepository.findById(1L)).thenReturn(Optional.of(journal));
        doThrow(new FiscalPeriodClosedException(5L))
                .when(fiscalPeriodService).validatePeriodOpen(5L);

        // When / Then
        assertThatThrownBy(() -> journalService.postJournal(1L))
                .isInstanceOf(FiscalPeriodClosedException.class)
                .hasMessageContaining("5");

        verify(journalRepository, never()).save(any());
        verify(balanceService, never()).updateBalances(any());
    }

    // ---------------------------------------------------------------- reverseJournal

    @Test
    @DisplayName("testReverseJournal_createsBalancingJournal — reversing a POSTED journal creates a mirror entry")
    void testReverseJournal_createsBalancingJournal() {
        // Given: a POSTED journal
        GlJournalEntity original = buildPostedJournal(
                new BigDecimal("750.00"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("750.00"));

        when(journalRepository.findById(1L)).thenReturn(Optional.of(original));
        when(journalRepository.findMaxJournalNumberWithPrefix(anyString())).thenReturn(Optional.empty());
        when(journalRepository.save(any(GlJournalEntity.class))).thenAnswer(inv -> {
            GlJournalEntity j = inv.getArgument(0);
            setId(j, 99L);
            return j;
        });

        GlJournalDto expectedDto = buildJournalDto(GlJournalStatus.APPROVED);
        when(journalMapper.toDto(any(GlJournalEntity.class))).thenReturn(expectedDto);

        // When
        GlJournalDto reversal = journalService.reverseJournal(1L, LocalDate.now());

        // Then — the reversal journal should exist
        assertThat(reversal).isNotNull();

        // Capture the two save() calls: one for reversal, one to mark original as REVERSED
        ArgumentCaptor<GlJournalEntity> captor = ArgumentCaptor.forClass(GlJournalEntity.class);
        verify(journalRepository, times(2)).save(captor.capture());

        List<GlJournalEntity> saved = captor.getAllValues();

        // First save is the reversal journal — lines should be swapped
        GlJournalEntity reversalEntity = saved.get(0);
        assertThat(reversalEntity.getLines()).hasSize(2);
        GlJournalLineEntity rl0 = reversalEntity.getLines().get(0);
        assertThat(rl0.getDebitAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(rl0.getCreditAmount()).isEqualByComparingTo(new BigDecimal("750.00"));

        // Second save marks original as REVERSED
        GlJournalEntity markedOriginal = saved.get(1);
        assertThat(markedOriginal.getStatus()).isEqualTo(GlJournalStatus.REVERSED);
    }

    @Test
    @DisplayName("reverseJournal on non-POSTED journal throws InvalidJournalStatusException")
    void testReverseJournal_notPosted_throwsException() {
        GlJournalEntity draft = GlJournalEntity.builder()
                .journalNumber("JV-202403-0001")
                .status(GlJournalStatus.DRAFT)
                .companyId(1L)
                .fiscalPeriodId(5L)
                .journalDate(LocalDate.now())
                .exchangeRate(BigDecimal.ONE)
                .build();
        setId(draft, 1L);

        when(journalRepository.findById(1L)).thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> journalService.reverseJournal(1L, null))
                .isInstanceOf(InvalidJournalStatusException.class);
    }

    // ---------------------------------------------------------------- helpers

    private GlJournalEntity buildApprovedJournal(BigDecimal dr1, BigDecimal cr1,
                                                   BigDecimal dr2, BigDecimal cr2) {
        return buildJournalWithLines(GlJournalStatus.APPROVED, dr1, cr1, dr2, cr2);
    }

    private GlJournalEntity buildPostedJournal(BigDecimal dr1, BigDecimal cr1,
                                                BigDecimal dr2, BigDecimal cr2) {
        return buildJournalWithLines(GlJournalStatus.POSTED, dr1, cr1, dr2, cr2);
    }

    private GlJournalEntity buildJournalWithLines(GlJournalStatus status,
                                                   BigDecimal dr1, BigDecimal cr1,
                                                   BigDecimal dr2, BigDecimal cr2) {
        GlJournalLineEntity line1 = GlJournalLineEntity.builder()
                .lineNumber(1)
                .account(debitAccount)
                .debitAmount(dr1)
                .creditAmount(cr1)
                .baseDebitAmount(dr1)
                .baseCreditAmount(cr1)
                .build();

        GlJournalLineEntity line2 = GlJournalLineEntity.builder()
                .lineNumber(2)
                .account(creditAccount)
                .debitAmount(dr2)
                .creditAmount(cr2)
                .baseDebitAmount(dr2)
                .baseCreditAmount(cr2)
                .build();

        BigDecimal totalDr = dr1.add(dr2);
        BigDecimal totalCr = cr1.add(cr2);

        GlJournalEntity journal = GlJournalEntity.builder()
                .journalNumber("JV-202403-0001")
                .journalType(GlJournalType.ADJUSTMENT)
                .status(status)
                .companyId(1L)
                .fiscalPeriodId(5L)
                .journalDate(LocalDate.of(2024, 3, 15))
                .currencyCode("PKR")
                .exchangeRate(BigDecimal.ONE)
                .totalDebit(totalDr)
                .totalCredit(totalCr)
                .isAutoReverse(false)
                .build();
        setId(journal, 1L);

        line1.setJournal(journal);
        line2.setJournal(journal);
        journal.getLines().add(line1);
        journal.getLines().add(line2);

        return journal;
    }

    private GlJournalDto buildJournalDto(GlJournalStatus status) {
        return new GlJournalDto(
                1L, "JV-202403-0001", GlJournalType.ADJUSTMENT, status,
                1L, 5L, LocalDate.now(), LocalDate.now(),
                "PKR", BigDecimal.ONE, "Test",
                null, null, null,
                new BigDecimal("1000.00"), new BigDecimal("1000.00"),
                false, null, null, null,
                null, null, null, LocalDateTime.now(),
                List.of(), LocalDateTime.now(), LocalDateTime.now());
    }

    /**
     * Reflectively sets the {@code id} field on a {@link com.khantrader.erp.core.entity.BaseEntity}.
     * Required because the field is set by JPA, not via a setter.
     */
    private void setId(Object entity, Long id) {
        try {
            var field = entity.getClass().getSuperclass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            // Try parent of parent (in case of multi-level hierarchy)
            try {
                var field = entity.getClass().getSuperclass().getSuperclass().getDeclaredField("id");
                field.setAccessible(true);
                field.set(entity, id);
            } catch (Exception ex) {
                throw new RuntimeException("Could not set id on entity: " + entity.getClass(), ex);
            }
        }
    }
}
