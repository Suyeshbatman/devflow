package com.devflow.notification.config;

// [IMPORT] @Value: an ANNOTATION that injects one configuration value.
import org.springframework.beans.factory.annotation.Value;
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
    // [FIELD] NEW: page origins allowed to open WebSockets, e.g. {"http://localhost:5173"}.
    private final String[] allowedOrigins;

    // [CONSTRUCTOR]
    public WebSocketConfig(StompAuthChannelInterceptor authInterceptor, @Value("${devflow.websocket.allowed-origins}") String[] allowedOrigins) {
        this.authInterceptor = authInterceptor;
        this.allowedOrigins = allowedOrigins;
    }

    // [ANNOTATION] + [METHOD] [BG-STARTUP ②] WHERE browsers connect.
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                // [METHOD CALL] Accept handshakes whose Origin header matches one of these patterns.
                //   Same-origin pages (this service's own test page) are always accepted anyway.
                .setAllowedOriginPatterns(allowedOrigins);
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
