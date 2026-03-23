package com.khantrader.erp.ap.mapper;

import com.khantrader.erp.ap.dto.ApInvoiceDto;
import com.khantrader.erp.ap.dto.ApInvoiceSummaryDto;
import com.khantrader.erp.ap.dto.InvoiceLineDto;
import com.khantrader.erp.ap.entity.ApInvoiceEntity;
import com.khantrader.erp.ap.entity.ApInvoiceLineEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for converting between AP invoice entities and DTOs.
 */
@Mapper(componentModel = "spring")
public interface ApInvoiceMapper {

    @Mapping(target = "invoiceId", source = "id")
    @Mapping(target = "companyId", source = "company.id")
    @Mapping(target = "supplierId", source = "supplier.id")
    @Mapping(target = "supplierName", source = "supplier.supplierName")
    @Mapping(target = "fiscalPeriodId", source = "fiscalPeriod.id")
    @Mapping(target = "glJournalId", source = "glJournal.id")
    ApInvoiceDto toDto(ApInvoiceEntity entity);

    @Mapping(target = "invoiceId", source = "id")
    @Mapping(target = "supplierId", source = "supplier.id")
    @Mapping(target = "supplierName", source = "supplier.supplierName")
    ApInvoiceSummaryDto toSummaryDto(ApInvoiceEntity entity);

    @Mapping(target = "lineId", source = "id")
    @Mapping(target = "glAccountId", source = "glAccount.id")
    @Mapping(target = "glAccountCode", source = "glAccount.accountCode")
    InvoiceLineDto toLineDto(ApInvoiceLineEntity lineEntity);
}
