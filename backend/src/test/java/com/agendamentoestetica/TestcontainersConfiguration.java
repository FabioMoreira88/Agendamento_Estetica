package com.agendamentoestetica;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetup;
import java.io.IOException;
import java.net.ServerSocket;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    /** Servidor de e-mail em memória. A porta é escolhida antes, para continuar a mesma se um teste o reiniciar. */
    @Bean(initMethod = "start", destroyMethod = "stop")
    GreenMail mailServer() throws IOException {
        try (ServerSocket free = new ServerSocket(0)) {
            return new GreenMail(
                    new ServerSetup(free.getLocalPort(), "localhost", ServerSetup.PROTOCOL_SMTP));
        }
    }

    @Bean
    DynamicPropertyRegistrar mailPort(GreenMail mailServer) {
        return registry -> registry.add("SMTP_PORT", () -> mailServer.getSmtp().getPort());
    }

    @Bean(destroyMethod = "stop")
    WhatsAppStub whatsApp() throws IOException {
        return new WhatsAppStub();
    }

    @Bean
    DynamicPropertyRegistrar whatsAppUrl(WhatsAppStub whatsApp) {
        return registry -> registry.add("app.whatsapp.api-url", whatsApp::url);
    }

    @Bean(destroyMethod = "stop")
    ExpoStub expo() throws IOException {
        return new ExpoStub();
    }

    @Bean
    DynamicPropertyRegistrar expoUrl(ExpoStub expo) {
        return registry -> registry.add("app.push.api-url", expo::url);
    }

    @Bean(destroyMethod = "stop")
    ViaCepStub viaCepServer() throws IOException {
        return new ViaCepStub();
    }

    @Bean
    DynamicPropertyRegistrar viaCepUrl(ViaCepStub viaCepServer) {
        return registry -> registry.add("app.postal-code.api-url", viaCepServer::url);
    }

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:18-alpine"));
    }

    @Bean
    @ServiceConnection(name = "redis")
    GenericContainer<?> redis() {
        return new GenericContainer<>(DockerImageName.parse("redis:8-alpine")).withExposedPorts(6379);
    }
}
