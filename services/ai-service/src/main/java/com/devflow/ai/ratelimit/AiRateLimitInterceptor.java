package com.devflow.ai.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AiRateLimitInterceptor implements HandlerInterceptor {

    // [FIELD]
    private final AiRateLimiter limiter;

    // [CONSTRUCTOR]
    public AiRateLimitInterceptor(AiRateLimiter limiter) {
        this.limiter = limiter;
    }

    // [ANNOTATION] + [METHOD] [BG-REQUEST ①] Runs BEFORE the controller method. Return true = continue.
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // [LOCAL VARIABLE] [BG-REQUEST ②] Set earlier by the security filter chain, from the JWT.
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return true;     // security has already rejected unauthenticated calls; nothing to count
        }

        // getName() = the JWT's "sub" claim = the user id.
        RateLimitDecision decision = limiter.tryAcquire(auth.getName());

        // Informational headers, so clients can see their budget.
        response.setHeader("X-RateLimit-Limit", String.valueOf(decision.limit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(decision.remaining()));

        if (!decision.allowed()) {
            throw new RateLimitExceededException(decision.limit(), decision.secondsUntilReset());
        }
        return true;
    }
}
