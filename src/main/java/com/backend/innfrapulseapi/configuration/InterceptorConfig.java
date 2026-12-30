package com.backend.innfrapulseapi.configuration;

import com.backend.innfrapulseapi.interceptor.TokenValidInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class InterceptorConfig implements WebMvcConfigurer {

    private final TokenValidInterceptor tokenValidInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        WebMvcConfigurer.super.addInterceptors(registry);

        // ENFORCE ACTIVE TOKEN VALIDATION
        registry.addInterceptor(tokenValidInterceptor)
                .addPathPatterns("/api/rest/**")
                .excludePathPatterns(
                        "/api/rest/v1/auth/login",
                        "/api/rest/v1/auth/register",
                        "/api/rest/v1/auth/re-login",
                        "/api/rest/v1/auth/refresh",
                        "/api/rest/v1/auth/logout",
                        "/api/rest/v1/auth/session",
                        "/api/rest/v1/auth/generate/secret-key",
                        "/api/rest/v1/auth/otp/**",
                        "/api/rest/v1/auth/qr/**",
                        "/api/rest/open/**",
                        "/error"
                );
    }
}
