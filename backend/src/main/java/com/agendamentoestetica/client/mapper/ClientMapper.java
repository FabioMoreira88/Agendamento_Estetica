package com.agendamentoestetica.client.mapper;

import com.agendamentoestetica.client.dto.ClientDetails;
import com.agendamentoestetica.client.dto.ClientDtos;
import com.agendamentoestetica.client.entity.Client;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ClientMapper {

    private ClientMapper() {}

    public static ClientDtos.Summary toSummary(Client client) {
        ClientDetails details = client.getDetails();
        return new ClientDtos.Summary(
                client.getId(),
                details.name(),
                details.phone(),
                details.whatsapp(),
                details.email(),
                client.isActive());
    }

    public static ClientDtos.Response toResponse(Client client) {
        ClientDetails details = client.getDetails();
        return new ClientDtos.Response(
                client.getId(),
                details.name(),
                details.cpf(),
                details.phone(),
                details.whatsapp(),
                details.email(),
                details.birthDate(),
                details.address(),
                details.preferences(),
                details.notes(),
                details.whatsappNotices(),
                client.getDeletionRequestedAt(),
                client.isActive(),
                client.getVersion(),
                client.getCreatedAt(),
                client.getUpdatedAt());
    }

    /** Campos acompanhados pela auditoria, que grava só os nomes dos que mudaram. */
    public static Map<String, Object> toAuditState(ClientDetails details) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("name", details.name());
        state.put("cpf", details.cpf());
        state.put("phone", details.phone());
        state.put("whatsapp", details.whatsapp());
        state.put("email", details.email());
        state.put("birthDate", details.birthDate());
        state.put("address", details.address());
        state.put("preferences", details.preferences());
        state.put("notes", details.notes());
        state.put("whatsappNotices", details.whatsappNotices());
        return state;
    }
}
