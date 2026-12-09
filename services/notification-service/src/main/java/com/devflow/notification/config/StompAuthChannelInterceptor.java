package com.devflow.notification.config;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
// [CLASS] Authenticates WebSocket connections using the JWT sent inside the STOMP CONNECT frame.
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    // [FIELD] [BG-STARTUP ①] The SAME decoder bean used for HTTP (JwtConfig): signature, expiry, issuer.
    private final JwtDecoder jwtDecoder;

    // [CONSTRUCTOR]
    public StompAuthChannelInterceptor(JwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    // [ANNOTATION] + [METHOD] [BG-REQUEST ②] Called for EVERY inbound frame, before Spring processes it.
    //   Return the message to let it through; throw to reject it.
    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        // [LOCAL VARIABLE] [STATIC METHOD CALL] A view of this frame's STOMP headers.
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        // Only the CONNECT frame carries the token. Later frames belong to the already-identified session.
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            // [LOCAL VARIABLE] [METHOD CALL] Read the "Authorization" header the browser put in the CONNECT frame.
            String header = accessor.getFirstNativeHeader("Authorization");
            if (header == null || !header.startsWith("Bearer ")) {
                throw new MessagingException("Missing Bearer token in CONNECT frame");
            }
            try {
                // [LOCAL VARIABLE] [METHOD CALL] substring(7): drop the "Bearer " prefix (7 characters).
                Jwt jwt = jwtDecoder.decode(header.substring(7));
                // [METHOD CALL] [BG-REQUEST ③] Attach the identity to THIS WebSocket session.
                accessor.setUser(new JwtAuthenticationToken(jwt));
            } catch (JwtException ex) {
                throw new MessagingException("Invalid token: " + ex.getMessage());
            }
        }
        // [KEYWORD] return: let the frame continue.
        return message;
    }
}