package com.agendamentoestetica.organization;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendamentoestetica.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

@IntegrationTest
class UnitImageApiTests {

    private static final String PATH = "/api/v1/unit-images";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private String adminId;
    private UUID unit;

    @BeforeEach
    void createUnit() {
        adminId = jdbc.queryForObject(
                "SELECT id::text FROM app_user WHERE email = ?::citext", String.class, IntegrationTest.ADMIN_EMAIL);
        unit = UUID.randomUUID();
        jdbc.update(
                "INSERT INTO unit (id, name, time_zone, active, version, created_at, updated_at)"
                        + " VALUES (?, ?, 'America/Sao_Paulo', true, 0, now(), now())",
                unit,
                "Unidade " + unit);
    }

    @Test
    void anImageIsReplacedAndRemoved() throws Exception {
        byte[] first = image("png", 40, 20);
        byte[] second = image("png", 30, 30);
        String firstId = id(upload(unit, first).andExpect(status().isOk()));
        // Sem token, como o navegador pede.
        mvc.perform(get(PATH + "/" + firstId))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(first))
                .andExpect(header().string("Cache-Control", containsString("immutable")));

        String secondId = id(upload(unit, second).andExpect(status().isOk()));
        mvc.perform(get(PATH + "/" + firstId)).andExpect(status().isNotFound());
        as(get(PATH))
                .andExpect(jsonPath("$[?(@.unitId == '%s')].id".formatted(unit)).value(secondId));

        as(delete(PATH + "/" + secondId), "unit:manage").andExpect(status().isNoContent());
        as(get(PATH)).andExpect(jsonPath("$[?(@.unitId == '%s')]".formatted(unit)).isEmpty());
    }

    @Test
    void theCompanyHasItsOwnImage() throws Exception {
        String first = id(upload(null, image("png", 10, 10)).andExpect(status().isOk()));
        String second = id(upload(null, image("png", 20, 20)).andExpect(status().isOk()));
        mvc.perform(get(PATH + "/" + first)).andExpect(status().isNotFound());
        as(delete(PATH + "/" + second), "unit:manage").andExpect(status().isNoContent());
    }

    @Test
    void onlyAPngOfAReasonableSizeIsAccepted() throws Exception {
        upload(unit, image("jpg", 10, 10)).andExpect(status().isBadRequest());
        upload(unit, image("png", 2001, 1)).andExpect(status().isBadRequest());
        upload(unit, "<svg onload='alert(1)'/> e mais texto".getBytes()).andExpect(status().isBadRequest());
        upload(unit, new byte[0]).andExpect(status().isBadRequest());
        upload(UUID.randomUUID(), image("png", 10, 10)).andExpect(status().isNotFound());
    }

    @Test
    void onlyWhoManagesEveryUnitChangesImages() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", image("png", 10, 10));
        for (String permission : new String[] {"unit:read", "unit:manage@" + unit}) {
            as(multipart(HttpMethod.PUT, PATH).file(file), permission).andExpect(status().isForbidden());
            as(delete(PATH + "/" + UUID.randomUUID()), permission).andExpect(status().isForbidden());
        }
        mvc.perform(multipart(HttpMethod.PUT, PATH).file(file)).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
    }

    private ResultActions upload(UUID unitId, byte[] content) throws Exception {
        var request = multipart(HttpMethod.PUT, PATH).file(new MockMultipartFile("file", content));
        if (unitId != null) {
            request.param("unitId", unitId.toString());
        }
        return as(request, "unit:manage");
    }

    private ResultActions as(
            AbstractMockHttpServletRequestBuilder<?> request,
            String... permissions)
            throws Exception {
        return mvc.perform(request.with(user(adminId)
                .authorities(Arrays.stream(permissions)
                        .map(SimpleGrantedAuthority::new)
                        .toList())));
    }

    private static String id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static byte[] image(String format, int width, int height) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), format, output);
        return output.toByteArray();
    }
}
