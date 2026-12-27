package com.agendamentoestetica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** O cliente TypeScript é gerado deste arquivo, então ele precisa acompanhar a API. */
@IntegrationTest
class OpenApiContractTests {

    private static final Path CONTRACT = Path.of("../packages/api-client/openapi.json");
    private static final JsonMapper JSON =
            JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    @Autowired
    private MockMvc mvc;

    @Test
    void committedContractMatchesTheApi() throws Exception {
        String body = mvc.perform(get("/api/docs/openapi"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        JsonNode current = JSON.readTree(body);

        if (Boolean.getBoolean("openapi.update")) {
            Files.writeString(CONTRACT, JSON.writeValueAsString(current) + "\n");
        }
        assertThat(JSON.readTree(Files.readString(CONTRACT)))
                .as("Execute ./gradlew updateOpenApi e inclua o arquivo no commit")
                .isEqualTo(current);
    }
}
