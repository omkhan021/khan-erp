package com.khantrader.erp.ap.mapper;

import com.khantrader.erp.ap.dto.ApPaymentDto;
import com.khantrader.erp.ap.entity.ApPaymentAllocationEntity;
import com.khantrader.erp.ap.entity.ApPaymentEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for AP payment entities and DTOs.
 */
@Mapper(componentModel = "spring")
public interface ApPaymentMapper {

    @Mapping(target = "paymentId", source = "id")
    @Mapping(target = "companyId", source = "company.id")
    @Mapping(target = "supplierId", source = "supplier.id")
    @Mapping(target = "supplierName", source = "supplier.supplierName")
    @Mapping(target = "fiscalPeriodId", source = "fiscalPeriod.id")
    @Mapping(target = "glJournalId", source = "glJournal.id")
    ApPaymentDto toDto(ApPaymentEntity entity);

    @Mapping(target = "allocationId", source = "id")
    @Mapping(target = "invoiceId", source = "invoice.id")
    @Mapping(target = "invoiceNumber", source = "invoice.invoiceNumber")
    ApPaymentDto.AllocationDto toAllocationDto(ApPaymentAllocationEntity allocation);
}
