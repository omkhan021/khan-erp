package com.khantrader.erp.gl.mapper;

import com.khantrader.erp.gl.dto.GlJournalDto;
import com.khantrader.erp.gl.dto.GlJournalLineDto;
import com.khantrader.erp.gl.entity.GlJournalEntity;
import com.khantrader.erp.gl.entity.GlJournalLineEntity;
import org.mapstruct.*;

import java.util.List;

/**
 * MapStruct mapper for GL journal entities and DTOs.
 */
@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface GlJournalMapper {

    @Mapping(target = "reversedJournalId",
             expression = "java(entity.getReversedJournal() != null ? entity.getReversedJournal().getId() : null)")
    @Mapping(target = "reversedJournalNumber",
             expression = "java(entity.getReversedJournal() != null ? entity.getReversedJournal().getJournalNumber() : null)")
    GlJournalDto toDto(GlJournalEntity entity);

    List<GlJournalDto> toDtoList(List<GlJournalEntity> entities);

    @Mapping(target = "accountId",   source = "account.id")
    @Mapping(target = "accountCode", source = "account.accountCode")
    @Mapping(target = "accountName", source = "account.accountName")
    GlJournalLineDto toLineDto(GlJournalLineEntity line);

    List<GlJournalLineDto> toLineDtoList(List<GlJournalLineEntity> lines);
}
