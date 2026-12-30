package com.agendamentoestetica.organization.mapper;

import com.agendamentoestetica.organization.dto.UnitDtos;
import com.agendamentoestetica.organization.entity.Unit;
import java.util.LinkedHashMap;
import java.util.Map;

public final class UnitMapper {

    private UnitMapper() {}

    public static UnitDtos.Response toResponse(Unit unit) {
        return new UnitDtos.Response(
                unit.getId(),
                unit.getName(),
                unit.getPhone(),
                unit.getTimeZone(),
                unit.getAddress(),
                unit.isActive(),
                unit.getColor(),
                unit.getVersion(),
                unit.getCreatedAt(),
                unit.getUpdatedAt());
    }

    /** Campos acompanhados pela auditoria. */
    public static Map<String, Object> toAuditState(Unit unit) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", unit.getName());
        state.put("phone", unit.getPhone());
        state.put("timeZone", unit.getTimeZone());
        state.put("address", unit.getAddress());
        state.put("active", unit.isActive());
        state.put("color", unit.getColor());
        return state;
    }
}
