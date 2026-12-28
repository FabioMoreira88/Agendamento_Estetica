package com.agendamentoestetica.mail.service;

import com.agendamentoestetica.mail.Mail;
import com.agendamentoestetica.mail.Mailer;
import com.agendamentoestetica.mail.config.MailSettings;
import com.agendamentoestetica.mail.enums.MailResult;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import org.eclipse.angus.mail.smtp.SMTPAddressFailedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.mail.autoconfigure.MailProperties;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Envia por qualquer serviço que aceite SMTP. */
@Service
public class SmtpMailer implements Mailer {

    private static final Logger LOG = LoggerFactory.getLogger(SmtpMailer.class);

    private final JavaMailSender sender;
    private final String from;
    private final boolean configured;

    public SmtpMailer(JavaMailSender sender, MailProperties mail, MailSettings settings) {
        this.sender = sender;
        from = settings.from();
        configured = StringUtils.hasText(mail.getHost()) && StringUtils.hasText(from);
    }

    @Override
    public boolean isConfigured() {
        return configured;
    }

    @Override
    public MailResult send(Mail mail) {
        if (!configured) {
            return MailResult.UNAVAILABLE;
        }
        try {
            sender.send(compose(mail));
            return MailResult.SENT;
        } catch (MailAuthenticationException ex) {
            LOG.error("O serviço de e-mail recusou o usuário e a senha configurados");
            return MailResult.NOT_AUTHENTICATED;
        } catch (MailException | MessagingException | UnsupportedEncodingException ex) {
            MailResult result = classify(ex);
            // A mensagem do erro pode ter o endereço da pessoa, então só o tipo vai para o log.
            LOG.warn("Falha ao enviar um e-mail: {} ({})", result, rootName(ex));
            return result;
        }
    }

    private MimeMessage compose(Mail mail)
            throws MessagingException, UnsupportedEncodingException {
        MimeMessage message = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
        helper.setFrom(new InternetAddress(from, mail.senderName(), StandardCharsets.UTF_8.name()));
        helper.setTo(mail.to());
        helper.setSubject(mail.subject());
        helper.setText(mail.text());
        // Se a resposta do servidor se perder e o envio for repetido, o leitor de e-mail mostra uma mensagem só.
        message.setHeader("Message-ID", "<%s@%s>".formatted(mail.id(), from.substring(from.indexOf('@') + 1)));
        // Evita que respostas automáticas de férias voltem para cá.
        message.setHeader("Auto-Submitted", "auto-generated");
        return message;
    }

    private static MailResult classify(Exception ex) {
        if (ex instanceof MailSendException failed) {
            for (Exception cause : failed.getMessageExceptions()) {
                if (cause instanceof AuthenticationFailedException) {
                    return MailResult.NOT_AUTHENTICATED;
                }
                if (isRejectedForGood(cause)) {
                    return MailResult.ADDRESS_REJECTED;
                }
            }
        }
        return ex instanceof AddressException
                ? MailResult.ADDRESS_REJECTED
                : MailResult.UNAVAILABLE;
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
