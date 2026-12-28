package com.agendamentoestetica.postalcode.service;

import com.agendamentoestetica.postalcode.config.PostalCodeSettings;
import com.agendamentoestetica.postalcode.dto.PostalCodeDtos;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.regex.Pattern;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class PostalCodeService {

    private static final Pattern FORMAT = Pattern.compile("\\d{5}-?\\d{3}");

    private final ViaCep viaCep;
    private final StringRedisTemplate redis;
    private final JsonMapper json;
    private final PostalCodeSettings settings;

    public PostalCodeService(
            ViaCep viaCep, StringRedisTemplate redis, JsonMapper json, PostalCodeSettings settings) {
        this.viaCep = viaCep;
        this.redis = redis;
        this.json = json;
        this.settings = settings;
    }

    /** Só a equipe consulta, porque o serviço bloqueia quem o usa demais, e qualquer pessoa pode criar uma conta. */
    public PostalCodeDtos.Response find(String postalCode) {
        if (CurrentUser.scopeOf("client:manage").isEmpty()
                && CurrentUser.scopeOf("unit:manage").isEmpty()) {
            throw new AccessDeniedException("client:manage");
        }
        if (!FORMAT.matcher(postalCode).matches()) {
            throw ApiException.invalid("O CEP precisa ter 8 números.");
        }
        String digits = postalCode.replace("-", "");
        String key = "postal-code:" + digits;
        String saved = redis.opsForValue().get(key);
        if (saved != null) {
            return json.readValue(saved, PostalCodeDtos.Response.class);
        }
        PostalCodeDtos.Response found = viaCep.find(digits)
                .orElseThrow(() -> ApiException.notFound("CEP não encontrado. Confira ou preencha o endereço."));
        redis.opsForValue().set(key, json.writeValueAsString(found), settings.cacheTtl());
        return found;
    }
}
