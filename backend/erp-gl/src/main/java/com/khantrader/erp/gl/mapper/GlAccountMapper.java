package com.khantrader.erp.gl.mapper;

import com.khantrader.erp.gl.dto.GlAccountDto;
import com.khantrader.erp.gl.entity.GlAccountEntity;
import org.mapstruct.*;

import java.util.List;

/**
 * MapStruct mapper for GL account entities and DTOs.
 */
@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface GlAccountMapper {

    @Mapping(target = "parentAccountId",
             expression = "java(entity.getParentAccount() != null ? entity.getParentAccount().getId() : null)")
    @Mapping(target = "parentAccountCode",
             expression = "java(entity.getParentAccount() != null ? entity.getParentAccount().getAccountCode() : null)")
    @Mapping(target = "active", source = "active")
    @Mapping(target = "children", ignore = true)  // populated by service for tree requests
    GlAccountDto toDto(GlAccountEntity entity);

    List<GlAccountDto> toDtoList(List<GlAccountEntity> entities);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "parentAccount", ignore = true)  // resolved by service
    @Mapping(target = "childAccounts", ignore = true)
    @Mapping(target = "openingBalanceDr", ignore = true)
    @Mapping(target = "openingBalanceCr", ignore = true)
    @Mapping(target = "ytdBalanceDr", ignore = true)
    @Mapping(target = "ytdBalanceCr", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "version", ignore = true)
    GlAccountEntity toEntity(com.khantrader.erp.gl.dto.CreateGlAccountRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "accountCode", ignore = true)  // code changes not allowed after creation
    @Mapping(target = "companyId", ignore = true)
    @Mapping(target = "parentAccount", ignore = true)
    @Mapping(target = "childAccounts", ignore = true)
    @Mapping(target = "openingBalanceDr", ignore = true)
    @Mapping(target = "openingBalanceCr", ignore = true)
    @Mapping(target = "ytdBalanceDr", ignore = true)
    @Mapping(target = "ytdBalanceCr", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateEntity(com.khantrader.erp.gl.dto.UpdateGlAccountRequest request,
                      @MappingTarget GlAccountEntity entity);
}
