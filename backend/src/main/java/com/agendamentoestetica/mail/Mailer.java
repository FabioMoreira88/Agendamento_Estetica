package com.agendamentoestetica.mail;

import com.agendamentoestetica.mail.enums.MailResult;

public interface Mailer {

    /** Se o servidor tem o que precisa para enviar. */
    boolean isConfigured();

    /** Espera a resposta do serviço de envio. Não lança exceção em falhas de envio. */
    MailResult send(Mail mail);
}
