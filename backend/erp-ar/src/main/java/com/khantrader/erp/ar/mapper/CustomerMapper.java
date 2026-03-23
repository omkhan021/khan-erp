package com.khantrader.erp.ar.mapper;

import com.khantrader.erp.ar.dto.CustomerDto;
import com.khantrader.erp.ar.dto.CreateCustomerRequest;
import com.khantrader.erp.ar.dto.UpdateCustomerRequest;
import com.khantrader.erp.ar.entity.CustomerEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * MapStruct mapper for converting between {@link CustomerEntity} and customer DTOs.
 */
@Mapper(componentModel = "spring")
public interface CustomerMapper {

    @Mapping(target = "customerId", source = "id")
    @Mapping(target = "active", source = "active")
    CustomerDto toDto(CustomerEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "arControlAccount", ignore = true)
    @Mapping(target = "creditDays", source = "creditDays")
    @Mapping(target = "lastAgingDate", ignore = true)
    @Mapping(target = "avgDaysToPay", ignore = true)
    @Mapping(target = "avgOutstanding", ignore = true)
    @Mapping(target = "salesRepId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "version", ignore = true)
    CustomerEntity toEntity(CreateCustomerRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "company", ignore = true)
    @Mapping(target = "customerCode", ignore = true)
    @Mapping(target = "arControlAccount", ignore = true)
    @Mapping(target = "currencyCode", ignore = true)
    @Mapping(target = "ntnNo", ignore = true)
    @Mapping(target = "strNo", ignore = true)
    @Mapping(target = "lastAgingDate", ignore = true)
    @Mapping(target = "avgDaysToPay", ignore = true)
    @Mapping(target = "avgOutstanding", ignore = true)
    @Mapping(target = "salesRepId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateEntity(UpdateCustomerRequest request, @MappingTarget CustomerEntity entity);
}
