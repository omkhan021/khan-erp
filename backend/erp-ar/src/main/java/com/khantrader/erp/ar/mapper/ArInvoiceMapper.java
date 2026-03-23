package com.khantrader.erp.ar.mapper;

import com.khantrader.erp.ar.dto.ArInvoiceDto;
import com.khantrader.erp.ar.dto.ArInvoiceLineDto;
import com.khantrader.erp.ar.dto.ArInvoiceSummaryDto;
import com.khantrader.erp.ar.entity.ArInvoiceEntity;
import com.khantrader.erp.ar.entity.ArInvoiceLineEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for converting between AR invoice entities and DTOs.
 */
@Mapper(componentModel = "spring")
public interface ArInvoiceMapper {

    @Mapping(target = "invoiceId", source = "id")
    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "customerName", source = "customer.customerName")
    ArInvoiceDto toDto(ArInvoiceEntity entity);

    @Mapping(target = "invoiceId", source = "id")
    @Mapping(target = "customerName", source = "customer.customerName")
    ArInvoiceSummaryDto toSummaryDto(ArInvoiceEntity entity);

    @Mapping(target = "lineId", source = "id")
    @Mapping(target = "glAccountId", source = "glAccount.id")
    ArInvoiceLineDto toLineDto(ArInvoiceLineEntity lineEntity);
}
