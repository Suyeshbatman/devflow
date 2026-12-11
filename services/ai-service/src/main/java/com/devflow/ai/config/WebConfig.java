package com.devflow.ai.config;

import com.devflow.ai.ratelimit.AiRateLimitInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AiRateLimitInterceptor rateLimitInterceptor;

    public WebConfig(AiRateLimitInterceptor rateLimitInterceptor) {
        this.rateLimitInterceptor = rateLimitInterceptor;
    }

    // [ANNOTATION] + [METHOD]
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/ai/review", "/api/ai/pr-summary", "/api/ai/prompt", "/api/ai/jobs/pr-summary", "/api/ai/jobs/review");
    }
}
