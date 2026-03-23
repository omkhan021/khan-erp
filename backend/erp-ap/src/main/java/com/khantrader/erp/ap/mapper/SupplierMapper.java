package com.khantrader.erp.ap.mapper;

import com.khantrader.erp.ap.dto.SupplierDto;
import com.khantrader.erp.ap.entity.SupplierEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for converting between {@link SupplierEntity} and supplier DTOs.
 */
@Mapper(componentModel = "spring")
public interface SupplierMapper {

    @Mapping(target = "id", source = "id")
    @Mapping(target = "companyId", source = "company.id")
    @Mapping(target = "apControlAccountId", source = "apControlAccount.id")
    @Mapping(target = "apControlAccountCode", source = "apControlAccount.accountCode")
    @Mapping(target = "active", source = "active")
    SupplierDto toDto(SupplierEntity entity);
}
