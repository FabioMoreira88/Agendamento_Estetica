package com.agendamentoestetica.notifications.channel;

import com.agendamentoestetica.notifications.dto.OutgoingMessage;
import com.agendamentoestetica.notifications.enums.AttemptResult;
import com.agendamentoestetica.notifications.enums.Channel;
import com.agendamentoestetica.client.ClientSummary;
import java.util.Optional;

/** Um meio de envio. Para acrescentar outro, crie uma implementação e o valor dela em {@link Channel}. */
public interface NotificationChannel {

    Channel channel();

    /** Se o servidor tem o que precisa para enviar por aqui. */
    boolean isConfigured();

    /** Onde o cliente recebe, ou vazio se ele não informou. */
    Optional<String> addressOf(ClientSummary client);

    /** Espera a resposta do serviço de envio. Não lança exceção em falhas de envio. */
    AttemptResult send(String address, OutgoingMessage message);
}
