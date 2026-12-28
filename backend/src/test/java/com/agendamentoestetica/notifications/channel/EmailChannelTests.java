package com.agendamentoestetica.notifications.channel;

import static org.assertj.core.api.Assertions.assertThat;

import com.agendamentoestetica.notifications.config.NotificationProperties;
import com.agendamentoestetica.notifications.dto.OutgoingMessage;
import com.agendamentoestetica.notifications.enums.AttemptResult;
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

class EmailChannelTests {

    private static final OutgoingMessage MESSAGE =
            new OutgoingMessage(UUID.randomUUID(), "Centro", "Clara", "Horário marcado", "Seu horário foi marcado.");

    /** Só a recusa definitiva do endereço encerra as tentativas. */
    @ParameterizedTest
    @CsvSource({"550, ADDRESS_REJECTED", "450, UNAVAILABLE"})
    void theAnswerAboutTheAddressDecidesWhetherToTryAgain(int code, AttemptResult expected) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
                ExecutorService executor = Executors.newSingleThreadExecutor()) {
            executor.submit(() -> refuseRecipient(server, code));
            assertThat(channel("localhost", server.getLocalPort()).send("clara@teste.local", MESSAGE))
                    .isEqualTo(expected);
        }
    }

    @Test
    void anInvalidAddressIsNotTriedAgain() {
        assertThat(channel("localhost", 1).send("clara@@teste", MESSAGE)).isEqualTo(AttemptResult.ADDRESS_REJECTED);
    }

    @Test
    void withoutAServerNothingIsSent() {
        EmailChannel channel = channel("", 1);
        assertThat(channel.isConfigured()).isFalse();
        assertThat(channel.send("clara@teste.local", MESSAGE)).isEqualTo(AttemptResult.UNAVAILABLE);
    }

    private static EmailChannel channel(String host, int port) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port);
        MailProperties mail = new MailProperties();
        mail.setHost(host);
        return new EmailChannel(sender, mail, new NotificationProperties("avisos@teste.local"));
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
