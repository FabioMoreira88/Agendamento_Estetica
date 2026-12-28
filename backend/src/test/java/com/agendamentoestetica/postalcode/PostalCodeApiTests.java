package com.agendamentoestetica.postalcode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.agendamentoestetica.ViaCepStub;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class PostalCodeApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ViaCepStub viaCep;

    @Test
    void theAddressIsFoundAndAskedOnlyOnce() throws Exception {
        viaCep.answer("01001000", """
                {"cep": "01001-000", "logradouro": "Praça da Sé", "complemento": "lado ímpar", "bairro": "Sé",
                    "localidade": "São Paulo", "uf": "SP"}""");
        for (String written : new String[] {"01001-000", "01001000"}) {
            find(written, "client:manage@" + UUID.randomUUID())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.street").value("Praça da Sé"))
                    .andExpect(jsonPath("$.district").value("Sé"))
                    .andExpect(jsonPath("$.city").value("São Paulo"))
                    .andExpect(jsonPath("$.state").value("SP"));
        }
        assertThat(viaCep.timesAsked("01001000")).isEqualTo(1);
    }

    @Test
    void aCityWithASinglePostalCodeHasNoStreet() throws Exception {
        viaCep.answer("18170000", """
                {"cep": "18170-000", "logradouro": "", "bairro": "", "localidade": "Piedade", "uf": "SP"}""");
        find("18170000", "unit:manage")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.street").doesNotExist())
                .andExpect(jsonPath("$.city").value("Piedade"));
    }

    @Test
    void anUnknownOrMalformedPostalCodeIsExplained() throws Exception {
        find("99999999", "client:manage").andExpect(status().isNotFound());
        find("1234", "client:manage").andExpect(status().isBadRequest());
        find("0100100a", "client:manage").andExpect(status().isBadRequest());
    }

    @Test
    void aFailureOfTheServiceIsNotAnUnknownPostalCode() throws Exception {
        viaCep.answer("20040002", "");
        find("20040002", "client:manage")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("POSTAL_CODE_UNAVAILABLE"));
        viaCep.answer("20040003", "{\"mensagem\": \"manutenção\"}");
        find("20040003", "client:manage").andExpect(status().isServiceUnavailable());
    }

    @Test
    void onlyWhoRegistersAddressesAsks() throws Exception {
        find("01001000", "client:read").andExpect(status().isForbidden());
        find("01001000", "ROLE_CLIENT").andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/postal-codes/01001000")).andExpect(status().isUnauthorized());
    }

    private ResultActions find(String postalCode, String... authorities) throws Exception {
        return mvc.perform(get("/api/v1/postal-codes/" + postalCode)
                .with(user(UUID.randomUUID().toString())
                        .authorities(Arrays.stream(authorities)
                                .map(SimpleGrantedAuthority::new)
                                .toList())));
    }
}
