package com.agendamentoestetica.push;

import com.agendamentoestetica.push.enums.PushResult;
import java.util.UUID;

public interface Push {

    /** Se o servidor tem o que precisa para enviar. */
    boolean isConfigured();

    /** Se a pessoa ativou os avisos em algum celular e continua com a conta aberta nele. */
    boolean reaches(UUID userId);

    /** Espera a resposta do serviço. Não lança exceção em falhas de envio. */
    PushResult send(PushMessage message);
}
