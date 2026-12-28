package com.agendamentoestetica.client.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientDirectory.AccountClients;
import com.agendamentoestetica.client.dto.ClientDetails;
import com.agendamentoestetica.client.dto.OwnNoticeDtos;
import com.agendamentoestetica.client.entity.Client;
import com.agendamentoestetica.client.repository.ClientRepository;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** O próprio cliente escolhe se recebe avisos pelo WhatsApp. */
@Service
public class OwnNoticeService {

    private final ClientRepository clients;
    private final ClientDirectory directory;
    private final AuditTrail audit;

    public OwnNoticeService(ClientRepository clients, ClientDirectory directory, AuditTrail audit) {
        this.clients = clients;
        this.directory = directory;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public OwnNoticeDtos.Response get() {
        return toResponse(directory.requireOwn());
    }

    /** Vale para todos os cadastros da conta, porque o aviso sai do cadastro em que o horário foi marcado. */
    @Transactional
    public OwnNoticeDtos.Response change(boolean whatsapp) {
        AccountClients own = directory.requireOwn();
        if (whatsapp && toResponse(own).number() == null) {
            throw ApiException.conflict("Seu cadastro não tem telefone. Fale com a unidade para incluir um.");
        }
        clients.findAllById(own.ids()).stream()
                .filter(client -> client.getDetails().whatsappNotices() != whatsapp)
                .forEach(client -> {
                    client.setWhatsappNotices(whatsapp);
                    audit.record(new AuditEntry(
                            whatsapp ? "client.whatsapp_accepted" : "client.whatsapp_refused",
                            "client",
                            client.getId(),
                            null,
                            Map.of()));
                });
        return toResponse(own);
    }

    private OwnNoticeDtos.Response toResponse(AccountClients own) {
        ClientDetails details = clients.findById(own.mainId()).map(Client::getDetails).orElseThrow();
        return new OwnNoticeDtos.Response(
                details.whatsappNotices(), details.whatsapp() == null ? details.phone() : details.whatsapp());
    }
}
