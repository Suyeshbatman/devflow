package com.devflow.notification.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;


@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    // [FIELD] Our token checker (the next file).
    private final StompAuthChannelInterceptor authInterceptor;

    // [CONSTRUCTOR]
    public WebSocketConfig(StompAuthChannelInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    // [ANNOTATION] + [METHOD] [BG-STARTUP ②] WHERE browsers connect.
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // ws://localhost:8084/ws is the WebSocket URL.
        registry.addEndpoint("/ws");
    }

    // [ANNOTATION] + [METHOD] [BG-STARTUP ③] HOW messages are routed.
    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // [METHOD CALL] The built-in in-memory broker handles destinations starting with "/queue".
        registry.enableSimpleBroker("/queue");
        // [METHOD CALL] Destinations starting with "/user" are rewritten to ONE user's own connections.
        registry.setUserDestinationPrefix("/user");
        // [METHOD CALL] Messages the BROWSER sends to "/app/..." would go to @MessageMapping methods (unused for now).
        registry.setApplicationDestinationPrefixes("/app");
    }

    // [ANNOTATION] + [METHOD] [BG-STARTUP ④] Run our interceptor on every frame coming FROM browsers.
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authInterceptor);
    }
}
