package com.khantrader.erp.ar.mapper;

import com.khantrader.erp.ar.dto.ArReceiptDto;
import com.khantrader.erp.ar.entity.ArReceiptEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for converting between {@link ArReceiptEntity} and receipt DTOs.
 */
@Mapper(componentModel = "spring")
public interface ArReceiptMapper {

    @Mapping(target = "receiptId", source = "id")
    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "customerName", source = "customer.customerName")
    @Mapping(target = "receiptMethod", expression = "java(entity.getReceiptMethod() != null ? entity.getReceiptMethod().name() : null)")
    ArReceiptDto toDto(ArReceiptEntity entity);
}
