package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.scheduling.dto.OwnClientDtos;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Os clientes que o próprio profissional atende ou já atendeu. Só o nome, porque o contato fica com a recepção. */
@Service
@Transactional(readOnly = true)
public class OwnClientService {

    private final AppointmentRepository appointments;
    private final AppointmentAccess access;
    private final ClientDirectory clients;

    public OwnClientService(AppointmentRepository appointments, AppointmentAccess access, ClientDirectory clients) {
        this.appointments = appointments;
        this.access = access;
        this.clients = clients;
    }

    public PageResponse<OwnClientDtos.Response> list(String search, int page, int size) {
        AppointmentAccess.Reach reach = access.reach();
        if (reach.professionalId() == null) {
            throw ApiException.forbidden("Seu usuário não está ligado a um profissional. Fale com um administrador.");
        }
        Set<UUID> attended = appointments.findClientsOf(
                reach.professionalId(), reach.own().everywhere(), reach.own().unitIds());
        PageResponse<ClientSummary> found =
                clients.searchByName(attended, search, page, size);
        List<OwnClientDtos.Response> items = found.items().stream()
                .map(client -> new OwnClientDtos.Response(client.id(), client.name()))
                .toList();
        return new PageResponse<>(items, found.page(), found.size(), found.totalItems(), found.totalPages());
    }
}
