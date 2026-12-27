package com.agendamentoestetica.organization.internal;

import java.util.LinkedHashMap;
import java.util.Map;

final class UnitMapper {

    private UnitMapper() {}

    static UnitDtos.Response toResponse(Unit unit) {
        return new UnitDtos.Response(
                unit.getId(),
                unit.getName(),
                unit.getPhone(),
                unit.getTimeZone(),
                unit.getAddress(),
                unit.isActive(),
                unit.getVersion(),
                unit.getCreatedAt(),
                unit.getUpdatedAt());
    }

    /** Campos acompanhados pela auditoria. */
    static Map<String, Object> toAuditState(Unit unit) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", unit.getName());
        state.put("phone", unit.getPhone());
        state.put("timeZone", unit.getTimeZone());
        state.put("address", unit.getAddress());
        state.put("active", unit.isActive());
        return state;
    }
}
