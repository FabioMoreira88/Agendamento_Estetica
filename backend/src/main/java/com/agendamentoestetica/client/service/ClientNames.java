package com.agendamentoestetica.client.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.client.entity.Client;
import com.agendamentoestetica.client.repository.ClientRepository;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ClientNames implements EntityNames {

    private final ClientRepository clients;

    public ClientNames(ClientRepository clients) {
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
