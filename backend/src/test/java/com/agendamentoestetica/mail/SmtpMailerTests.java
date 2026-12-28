package com.agendamentoestetica.mail;

import static org.assertj.core.api.Assertions.assertThat;

import com.agendamentoestetica.mail.config.MailSettings;
import com.agendamentoestetica.mail.enums.MailResult;
import com.agendamentoestetica.mail.service.SmtpMailer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.mail.autoconfigure.MailProperties;
import org.springframework.mail.javamail.JavaMailSenderImpl;

class SmtpMailerTests {

    /** Só a recusa definitiva do endereço encerra as tentativas. */
    @ParameterizedTest
    @CsvSource({"550, ADDRESS_REJECTED", "450, UNAVAILABLE"})
    void theAnswerAboutTheAddressDecidesWhetherToTryAgain(int code, MailResult expected) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
                ExecutorService executor = Executors.newSingleThreadExecutor()) {
            executor.submit(() -> refuseRecipient(server, code));
            assertThat(mailer("localhost", server.getLocalPort()).send(to("clara@teste.local")))
                    .isEqualTo(expected);
        }
    }

    @Test
    void anInvalidAddressIsNotTriedAgain() {
        assertThat(mailer("localhost", 1).send(to("clara@@teste"))).isEqualTo(MailResult.ADDRESS_REJECTED);
    }

    @Test
    void withoutAServerNothingIsSent() {
        SmtpMailer mailer = mailer("", 1);
        assertThat(mailer.isConfigured()).isFalse();
        assertThat(mailer.send(to("clara@teste.local"))).isEqualTo(MailResult.UNAVAILABLE);
    }

    private static SmtpMailer mailer(String host, int port) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port);
        MailProperties properties = new MailProperties();
        properties.setHost(host);
        return new SmtpMailer(sender, properties, new MailSettings("avisos@teste.local"));
    }

    private static Mail to(String address) {
        return new Mail(UUID.randomUUID(), "Centro", address, "Horário marcado", "Seu horário foi marcado.");
    }

    private static Void refuseRecipient(ServerSocket server, int code) throws IOException {
        try (Socket socket = server.accept();
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII))) {
            reply(socket, 220);
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                reply(socket, line.startsWith("RCPT") ? code : line.startsWith("QUIT") ? 221 : 250);
            }
        }
        return null;
    }

    private static void reply(Socket socket, int code) throws IOException {
        socket.getOutputStream().write((code + " resposta\r\n").getBytes(StandardCharsets.US_ASCII));
    }
}
