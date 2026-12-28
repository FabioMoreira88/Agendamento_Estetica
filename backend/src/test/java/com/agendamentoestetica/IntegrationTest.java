package com.agendamentoestetica;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

/** API inteira contra PostgreSQL e Redis reais. O contexto é compartilhado entre as classes de teste. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(
        properties = {
            "DB_PASSWORD=unused",
            "REDIS_PASSWORD=",
            "API_DOCS_ENABLED=true",
            "JWT_SECRET=chave-usada-somente-nos-testes-automatizados",
            "SMTP_HOST=localhost",
            "SMTP_FROM=avisos@teste.local",
            "SMTP_AUTH=false",
            "SMTP_STARTTLS=false",
            // Cada teste cria e envia os avisos quando precisa.
            "app.notifications.scheduled=false",
            "ADMIN_EMAIL=" + IntegrationTest.ADMIN_EMAIL,
            "ADMIN_PASSWORD=" + IntegrationTest.ADMIN_PASSWORD
        })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public @interface IntegrationTest {

    String ADMIN_EMAIL = "admin@teste.local";
    String ADMIN_PASSWORD = "senha-do-admin-de-teste";
}
