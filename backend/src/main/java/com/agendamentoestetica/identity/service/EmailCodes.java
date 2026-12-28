package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.identity.config.AuthProperties;
import com.agendamentoestetica.identity.enums.CodePurpose;
import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/**
 * Códigos de seis números que provam que a pessoa lê um e-mail. Ficam só no Redis, pelo prazo em que valem, e um código
 * novo invalida o anterior.
 */
@Component
public class EmailCodes {

    private static final int MAX_TRIES = 5;

    private static final RedisScript<Long> SAVE = RedisScript.of(
            """
            redis.call('DEL', KEYS[1])
            redis.call('HSET', KEYS[1], 'hash', ARGV[1])
            redis.call('PEXPIRE', KEYS[1], ARGV[2])
            return 1
            """,
            Long.class);

    /** A tentativa é contada antes de comparar. O código certo só vale uma vez. */
    private static final RedisScript<Long> USE = RedisScript.of(
            """
            local hash = redis.call('HGET', KEYS[1], 'hash')
            if not hash then return 0 end
            if redis.call('HINCRBY', KEYS[1], 'tries', 1) > tonumber(ARGV[2]) then
                redis.call('DEL', KEYS[1])
                return 0
            end
            if hash ~= ARGV[1] then return 0 end
            redis.call('DEL', KEYS[1])
            return 1
            """,
            Long.class);

    private final SecureRandom random = new SecureRandom();
    private final StringRedisTemplate redis;
    private final AuthProperties properties;

    public EmailCodes(StringRedisTemplate redis, AuthProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    public String issue(CodePurpose purpose, String email) {
        String code = "%06d".formatted(random.nextInt(1_000_000));
        redis.execute(
                SAVE,
                List.of(key(purpose, email)),
                hash(email, code),
                String.valueOf(properties.codeTtl().toMillis()));
        return code;
    }

    /** @return se o código estava certo, não venceu e ainda não tinha sido usado */
    public boolean use(CodePurpose purpose, String email, String code) {
        return redis.execute(
                        USE, List.of(key(purpose, email)), hash(email, code), String.valueOf(MAX_TRIES))
                == 1;
    }

    private static String key(CodePurpose purpose, String email) {
        return "auth:code:" + purpose + ":" + SecretTokens.hash(normalized(email));
    }

    private static String hash(String email, String code) {
        return SecretTokens.hash(normalized(email) + ":" + code);
    }

    private static String normalized(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
