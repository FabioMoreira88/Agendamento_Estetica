package com.agendamentoestetica.identity.internal;

import com.agendamentoestetica.shared.ErrorCode;
import com.agendamentoestetica.shared.web.ProblemWriter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;

/** Nega tudo por padrão: cada endpoint público precisa ser liberado explicitamente aqui. */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class SecurityConfiguration {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, ProblemWriter problems) {
        return http
                // A API não usa cookie de sessão do servidor, então não há sessão a proteger com token CSRF.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/api/docs", "/api/docs/**", "/api/swagger-ui/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, ex) ->
                                problems.write(response, ErrorCode.UNAUTHENTICATED, "Entre na sua conta para continuar."))
                        .accessDeniedHandler((request, response, ex) -> problems.write(
                                response, ErrorCode.FORBIDDEN, "Você não tem permissão para esta ação.")))
                .build();
    }

    /** Evita o usuário padrão com senha gerada pelo Spring Boot enquanto não há login. */
    @Bean
    UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException("Login indisponível");
        };
    }
}
