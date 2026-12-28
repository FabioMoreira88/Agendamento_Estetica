package com.agendamentoestetica.client.internal;

import com.agendamentoestetica.audit.EntityNames;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
class ClientNames implements EntityNames {

    private final ClientRepository clients;

    ClientNames(ClientRepository clients) {
        this.clients = clients;
    }

    @Override
    public String entityType() {
        return "client";
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        return clients.findAllById(ids).stream().collect(Collectors.toMap(Client::getId, Client::getName));
    }
}
