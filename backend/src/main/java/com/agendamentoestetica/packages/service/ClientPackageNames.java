package com.agendamentoestetica.packages.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.packages.entity.ClientPackage;
import com.agendamentoestetica.packages.repository.ClientPackageRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Na auditoria, o pacote aparece com o nome do cliente. */
@Component
public class ClientPackageNames implements EntityNames {

    private final ClientPackageRepository packages;
    private final ClientDirectory clients;

    public ClientPackageNames(ClientPackageRepository packages, ClientDirectory clients) {
        this.packages = packages;
        this.clients = clients;
    }

    @Override
    public String entityType() {
        return ClientPackageService.ENTITY_TYPE;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        List<ClientPackage> found = packages.findAllById(ids);
        Map<UUID, String> names = clients
                .findByIds(found.stream().map(ClientPackage::getClientId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ClientSummary::id, ClientSummary::name));
        return found.stream().collect(Collectors.toMap(ClientPackage::getId, sold -> names.get(sold.getClientId())));
    }
}
