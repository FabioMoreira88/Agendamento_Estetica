package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.identity.config.AuthProperties;
import com.agendamentoestetica.identity.entity.AppUser;
import com.agendamentoestetica.shared.enums.ErrorCode;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/**
 * Bloqueia tentativas de adivinhar senhas. A tentativa é contada antes de conferir a senha, para que várias chamadas
 * simultâneas não passem do limite.
 */
@Component
public class AttemptLimiter {

    /** Conta a tentativa e renova o prazo só até o limite, para que insistir não prolongue o bloqueio. */
    private static final RedisScript<Long> COUNT = RedisScript.of(
            """
            local count = redis.call('INCR', KEYS[1])
            if count <= tonumber(ARGV[1]) then redis.call('PEXPIRE', KEYS[1], ARGV[2]) end
            return count
            """,
            Long.class);

    /** Não cria a chave se ela já venceu, porque ficaria sem prazo. */
    private static final RedisScript<Long> GIVE_BACK = RedisScript.of(
            "if redis.call('EXISTS', KEYS[1]) == 1 then return redis.call('DECR', KEYS[1]) end return 0", Long.class);

    private final StringRedisTemplate redis;
    private final AuthProperties properties;

    public AttemptLimiter(StringRedisTemplate redis, AuthProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    public void countLogin(String email, String address) {
        count(addressKey(address), properties.maxAttemptsPerAddress());
        count(emailKey(email), properties.maxAttemptsPerAccount());
    }

    public void countPasswordChange(UUID userId) {
        count(userKey(userId), properties.maxAttemptsPerAccount());
    }

    /** Limita também quantos e-mails uma pessoa pode fazer outra receber. */
    public void countCodeRequest(String email, String address) {
        count("auth:attempts:code-address:" + SecretTokens.hash(address), properties.maxAttemptsPerAddress());
        count(
                "auth:attempts:code-email:" + SecretTokens.hash(email.toLowerCase(Locale.ROOT)),
                properties.maxAttemptsPerAccount());
    }

    /** Cada código já tem o próprio limite. Este impede testar muitos e-mails do mesmo lugar. */
    public void countCodeUse(String address) {
        count("auth:attempts:code-use:" + SecretTokens.hash(address), properties.maxAttemptsPerAddress());
    }

    /** O limite por endereço também volta uma tentativa, porque só os erros devem contar. */
    public void loginSucceeded(String email, String address) {
        redis.delete(emailKey(email));
        redis.execute(GIVE_BACK, List.of(addressKey(address)));
    }

    public void passwordChanged(AppUser user) {
        redis.delete(List.of(emailKey(user.getEmail()), userKey(user.getId())));
    }

    private void count(String key, int limit) {
        Long count = redis.execute(
                COUNT,
                List.of(key),
                String.valueOf(limit),
                String.valueOf(properties.lockDuration().toMillis()));
        if (count > limit) {
            throw new ApiException(
                    ErrorCode.TOO_MANY_ATTEMPTS, "Muitas tentativas. Aguarde alguns minutos e tente novamente.");
        }
    }

    /** O e-mail vira hash para que o Redis não guarde dados pessoais. */
    private static String emailKey(String email) {
        return "auth:attempts:email:" + SecretTokens.hash(email.toLowerCase(Locale.ROOT));
    }

    private static String addressKey(String address) {
        return "auth:attempts:address:" + SecretTokens.hash(address);
    }

    private static String userKey(UUID userId) {
        return "auth:attempts:user:" + userId;
    }
}
