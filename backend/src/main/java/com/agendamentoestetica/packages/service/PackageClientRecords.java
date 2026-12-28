package com.agendamentoestetica.packages.service;

import com.agendamentoestetica.client.ClientRecords;
import com.agendamentoestetica.packages.repository.ClientPackageRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PackageClientRecords implements ClientRecords {

    private final ClientPackageRepository packages;

    public PackageClientRecords(ClientPackageRepository packages) {
        this.packages = packages;
    }

    @Override
    public boolean has(UUID clientId) {
        return packages.existsByClientId(clientId);
    }
}
