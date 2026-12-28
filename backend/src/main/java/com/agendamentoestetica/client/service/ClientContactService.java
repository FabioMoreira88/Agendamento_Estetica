package com.agendamentoestetica.client.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.client.ClientContacts;
import com.agendamentoestetica.client.repository.ClientRepository;
import com.agendamentoestetica.client.validation.Digits;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClientContactService implements ClientContacts {

    private final ClientRepository clients;
    private final AuditTrail audit;

    public ClientContactService(ClientRepository clients, AuditTrail audit) {
        this.clients = clients;
        this.audit = audit;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void refuseWhatsapp(String number) {
        Digits.mobileVariants(number).stream()
                .flatMap(digits -> clients.findByAnyPhone(digits).stream())
                .filter(client -> client.getDetails().whatsappNotices())
                .forEach(client -> {
                    client.setWhatsappNotices(false);
                    audit.record(new AuditEntry("client.whatsapp_refused", "client", client.getId(), null, Map.of()));
                });
    }
}
