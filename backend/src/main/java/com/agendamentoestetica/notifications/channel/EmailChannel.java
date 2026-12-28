package com.agendamentoestetica.notifications.channel;

import com.agendamentoestetica.notifications.config.NotificationProperties;
import com.agendamentoestetica.notifications.dto.OutgoingMessage;
import com.agendamentoestetica.notifications.enums.AttemptResult;
import com.agendamentoestetica.notifications.enums.Channel;
import com.agendamentoestetica.client.ClientSummary;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.eclipse.angus.mail.smtp.SMTPAddressFailedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.mail.autoconfigure.MailProperties;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Envia por qualquer serviço que aceite SMTP. */
@Component
public class EmailChannel implements NotificationChannel {

    private static final Logger LOG = LoggerFactory.getLogger(EmailChannel.class);

    private final JavaMailSender sender;
    private final String from;
    private final boolean configured;

    public EmailChannel(JavaMailSender sender, MailProperties mail, NotificationProperties properties) {
        this.sender = sender;
        from = properties.emailFrom();
        configured = StringUtils.hasText(mail.getHost()) && StringUtils.hasText(from);
    }

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }

    @Override
    public boolean isConfigured() {
        return configured;
    }

    @Override
    public Optional<String> addressOf(ClientSummary client) {
        return Optional.ofNullable(client.email());
    }

    @Override
    public AttemptResult send(String address, OutgoingMessage message) {
        if (!configured) {
            return AttemptResult.UNAVAILABLE;
        }
        try {
            sender.send(compose(address, message));
            return AttemptResult.SENT;
        } catch (MailAuthenticationException ex) {
            LOG.error("O serviço de e-mail recusou o usuário e a senha configurados");
            return AttemptResult.NOT_AUTHENTICATED;
        } catch (MailException | MessagingException | UnsupportedEncodingException ex) {
            AttemptResult result = classify(ex);
            // A mensagem do erro pode ter o endereço do cliente, então só o tipo vai para o log.
            LOG.warn("Falha ao enviar um aviso por e-mail: {} ({})", result, rootName(ex));
            return result;
        }
    }

    private MimeMessage compose(String address, OutgoingMessage message)
            throws MessagingException, UnsupportedEncodingException {
        MimeMessage mail = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mail, StandardCharsets.UTF_8.name());
        helper.setFrom(new InternetAddress(from, message.senderName(), StandardCharsets.UTF_8.name()));
        helper.setTo(address);
        helper.setSubject(message.title());
        helper.setText("""
                Olá, %s.

                %s

                Este aviso é automático. Se precisar mudar alguma coisa, fale com a unidade.
                """.formatted(message.clientName(), message.body()));
        // Se a resposta do servidor se perder e o envio for repetido, o leitor de e-mail mostra uma mensagem só.
        mail.setHeader("Message-ID", "<%s@%s>".formatted(message.id(), from.substring(from.indexOf('@') + 1)));
        // Evita que respostas automáticas de férias voltem para cá.
        mail.setHeader("Auto-Submitted", "auto-generated");
        return mail;
    }

    private static AttemptResult classify(Exception ex) {
        if (ex instanceof MailSendException failed) {
            for (Exception cause : failed.getMessageExceptions()) {
                if (cause instanceof AuthenticationFailedException) {
                    return AttemptResult.NOT_AUTHENTICATED;
                }
                if (isRejectedForGood(cause)) {
                    return AttemptResult.ADDRESS_REJECTED;
                }
            }
        }
        return ex instanceof AddressException
                ? AttemptResult.ADDRESS_REJECTED
                : AttemptResult.UNAVAILABLE;
    }

    /** Os códigos SMTP que começam com 5 são definitivos. Os que começam com 4 pedem para tentar depois. */
    private static boolean isRejectedForGood(Exception cause) {
        for (Exception current = cause; current instanceof MessagingException messaging; ) {
            if (messaging instanceof SMTPAddressFailedException refused) {
                return refused.getReturnCode() >= 500;
            }
            current = messaging.getNextException();
        }
        return false;
    }

    private static String rootName(Exception ex) {
        Exception shown = ex instanceof MailSendException failed && failed.getMessageExceptions().length > 0
                ? failed.getMessageExceptions()[0]
                : ex;
        return shown.getClass().getSimpleName();
    }
}
