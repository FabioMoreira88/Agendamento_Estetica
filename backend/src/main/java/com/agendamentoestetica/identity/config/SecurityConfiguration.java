package com.agendamentoestetica.identity.config;

import com.agendamentoestetica.identity.controller.AuthController;
import com.agendamentoestetica.identity.service.AccessTokens;
import com.agendamentoestetica.shared.enums.ErrorCode;
import com.agendamentoestetica.shared.exception.ProblemWriter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

/** Nega tudo por padrão: cada endpoint público precisa ser liberado explicitamente aqui. */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@EnableConfigurationProperties(AuthProperties.class)
public class SecurityConfiguration {

    @Bean
    public SecurityFilterChain apiSecurity(HttpSecurity http, ProblemWriter problems, AccessTokens accessTokens) {
        AuthenticationEntryPoint unauthenticated = (request, response, ex) ->
                problems.write(response, ErrorCode.UNAUTHENTICATED, "Entre na sua conta para continuar.");
        AccessDeniedHandler forbidden = (request, response, ex) ->
                problems.write(response, ErrorCode.FORBIDDEN, "Você não tem permissão para esta ação.");
        return http
                // As chamadas usam token no cabeçalho. O único cookie, o de renovação, é SameSite=Strict.
                .csrf(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/api/docs", "/api/docs/**", "/api/swagger-ui/**").permitAll()
                        .requestMatchers(HttpMethod.POST, AuthController.PATH + "/*").permitAll()
                        // Marca do estabelecimento, que a página mostra sem enviar o token.
                        .requestMatchers(HttpMethod.GET, "/api/v1/unit-images/*").permitAll()
                        // Chamados por outros serviços. Cada um confere a assinatura de quem chama.
                        .requestMatchers("/api/v1/webhooks/*").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(server -> server
                        .jwt(jwt -> jwt.decoder(accessTokens.decoder()).jwtAuthenticationConverter(accessTokens))
                        .authenticationEntryPoint(unauthenticated)
                        .accessDeniedHandler(forbidden))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(unauthenticated)
                        .accessDeniedHandler(forbidden))
                .build();
    }

    /** Argon2id com 19 MiB, 2 iterações e 1 thread, o mínimo recomendado pela OWASP. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new Argon2PasswordEncoder(16, 32, 1, 19_456, 2);
    }
}
