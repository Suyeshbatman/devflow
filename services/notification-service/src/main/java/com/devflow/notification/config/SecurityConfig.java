package com.devflow.notification.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
// [CLASS] HTTP-level security. WebSocket MESSAGES are checked separately (StompAuthChannelInterceptor).
public class SecurityConfig {

    // [ANNOTATION] + [METHOD] [BG-STARTUP ①]
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // [BG-REQUEST ②]
                .authorizeHttpRequests(auth -> auth
                        // The test page and its URL are public (it contains no data).
                        .requestMatchers("/", "/index.html").permitAll()
                        // The WebSocket HANDSHAKE is public at the HTTP level;
                        // the token is checked in the STOMP CONNECT frame instead.
                        .requestMatchers("/ws", "/ws/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> { }));
        return http.build();
    }
}