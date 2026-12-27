package com.agendamentoestetica.identity.internal;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/** Emite e confere o JWT de acesso, que leva só o usuário e a sessão. As permissões são lidas a cada chamada. */
@Component
class AccessTokens implements Converter<Jwt, AbstractAuthenticationToken> {

    static final String SESSION_CLAIM = "sid";
    private static final String ISSUER = "agendamento-estetica";

    private final AuthProperties properties;
    private final AccessReader access;
    private final JwtEncoder encoder;
    private final NimbusJwtDecoder decoder;

    AccessTokens(AuthProperties properties, AccessReader access) {
        this.properties = properties;
        this.access = access;
        SecretKey key = new SecretKeySpec(properties.jwtSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.encoder = NimbusJwtEncoder.withSecretKey(key).build();
        this.decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        this.decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
    }

    JwtDecoder decoder() {
        return decoder;
    }

    String issue(UserSession session) {
        Instant now = Instant.now();
        return issue(session.getUserId(), session.getId(), now, now.plus(properties.accessTokenTtl()));
    }

    String issue(UUID userId, UUID sessionId, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(userId.toString())
                .claim(SESSION_CLAIM, sessionId.toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        return encoder.encode(JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        UUID sessionId = UUID.fromString(jwt.getClaimAsString(SESSION_CLAIM));
        List<AccessGrant> grants = access.forSession(sessionId, userId)
                .orElseThrow(() -> new InvalidBearerTokenException("Sessão encerrada"));
        return new JwtAuthenticationToken(jwt, companyWideAuthorities(grants), jwt.getSubject());
    }

    /**
     * Só os perfis que valem em todas as unidades viram autorização geral. Um perfil restrito a uma unidade não pode
     * liberar um endpoint que ainda não confere a unidade.
     */
    private static List<GrantedAuthority> companyWideAuthorities(List<AccessGrant> grants) {
        return grants.stream()
                .filter(grant -> grant.unitId() == null)
                .flatMap(grant -> grant.permissions().stream())
                .distinct()
                .<GrantedAuthority>map(SimpleGrantedAuthority::new)
                .toList();
    }
}
