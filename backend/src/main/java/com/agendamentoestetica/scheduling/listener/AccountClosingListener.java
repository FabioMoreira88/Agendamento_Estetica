package com.agendamentoestetica.scheduling.listener;

import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.identity.AccountClosing;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import com.agendamentoestetica.shared.exception.ApiException;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Sem a conta, o cliente não teria como saber de uma mudança no horário que marcou. */
@Component
public class AccountClosingListener {

    private final ClientDirectory clients;
    private final AppointmentRepository appointments;

    public AccountClosingListener(ClientDirectory clients, AppointmentRepository appointments) {
        this.clients = clients;
        this.appointments = appointments;
    }

    /** Vem antes de o cadastro se soltar da conta: depois disso já não se sabe de quem são os horários. */
    @EventListener
    @Order(Ordered.HIGHEST_PRECEDENCE)
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(AccountClosing closing) {
        clients.findByAccount(closing.userId())
                .filter(account -> appointments.countOpen(account.ids()) > 0)
                .ifPresent(account -> {
                    throw ApiException.conflict("Cancele os horários marcados antes de excluir a conta.");
                });
    }
}
