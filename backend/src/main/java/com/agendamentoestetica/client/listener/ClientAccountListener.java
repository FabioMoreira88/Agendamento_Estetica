package com.agendamentoestetica.client.listener;

import com.agendamentoestetica.client.service.ClientAccountsService;
import com.agendamentoestetica.identity.AccountClosing;
import com.agendamentoestetica.identity.ClientSignedUp;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
public class ClientAccountListener {

    private final ClientAccountsService accounts;

    public ClientAccountListener(ClientAccountsService accounts) {
        this.accounts = accounts;
    }

    @EventListener
    public void on(ClientSignedUp signUp) {
        accounts.open(signUp);
    }

    /** Por último, porque os outros módulos precisam da ligação para saber de quem é a conta. */
    @EventListener
    @Order(Ordered.LOWEST_PRECEDENCE)
    public void on(AccountClosing closing) {
        accounts.close(closing.userId());
    }
}
