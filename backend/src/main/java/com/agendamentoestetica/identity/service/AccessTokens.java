package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.identity.config.AuthProperties;
import com.agendamentoestetica.identity.dto.AccessGrant;
import com.agendamentoestetica.identity.entity.UserSession;
import com.agendamentoestetica.identity.enums.RoleCode;
import com.agendamentoestetica.shared.CurrentUser;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/** Emite e confere o JWT de acesso, que leva só o usuário e a sessão. As permissões são lidas a cada chamada. */
@Component
public class AccessTokens implements Converter<Jwt, AbstractAuthenticationToken> {

    public static final String SESSION_CLAIM = "sid";
    private static final String ISSUER = "agendamento-estetica";

    private final AuthProperties properties;
    private final AccessReader access;
    private final JwtEncoder encoder;
    private final NimbusJwtDecoder decoder;

    public AccessTokens(AuthProperties properties, AccessReader access) {
        this.properties = properties;
        this.access = access;
        SecretKey key = new SecretKeySpec(properties.jwtSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.encoder = NimbusJwtEncoder.withSecretKey(key).build();
        this.decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        this.decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
    }

    public JwtDecoder decoder() {
        return decoder;
    }

    public String issue(UserSession session) {
        Instant now = Instant.now();
        return issue(session.getUserId(), session.getId(), now, now.plus(properties.accessTokenTtl()));
    }

    public String issue(UUID userId, UUID sessionId, Instant issuedAt, Instant expiresAt) {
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
        return new JwtAuthenticationToken(jwt, authorities(grants), jwt.getSubject());
    }

    /** Permissão que vale em todas as unidades vira {@code permissao}; em uma só, {@code permissao@unidade}. */
    private static List<GrantedAuthority> authorities(List<AccessGrant> grants) {
        Stream<String> permissions = grants.stream()
                .flatMap(grant -> grant.permissions().stream()
                        .map(permission -> grant.unitId() == null
                                ? permission
                                : CurrentUser.unitAuthority(permission, grant.unitId())));
        Stream<String> roles = grants.stream()
                .map(AccessGrant::role)
                .filter(role -> role == RoleCode.ADMIN || role == RoleCode.CLIENT)
                .map(role -> role == RoleCode.ADMIN ? CurrentUser.ADMIN_AUTHORITY : CurrentUser.CLIENT_AUTHORITY);
        return Stream.concat(permissions, roles)
                .distinct()
                .<GrantedAuthority>map(SimpleGrantedAuthority::new)
                .toList();
    }
}
