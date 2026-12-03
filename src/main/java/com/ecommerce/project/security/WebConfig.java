package com.ecommerce.project.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${frontend.url:}")
    String frontEndUrl;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        if (frontEndUrl != null && !frontEndUrl.isBlank()) {
            registry.addMapping("/**")
                    .allowedOriginPatterns(
                            frontEndUrl.trim(),
                            "https://*.vercel.app",
                            "http://localhost:3000",
                            "http://localhost:5173"
                    )
                    .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                    .allowedHeaders("*")
                    .allowCredentials(true);
        } else {
            registry.addMapping("/**")
                    .allowedOriginPatterns(
                            "https://*.vercel.app",
                            "http://localhost:3000",
                            "http://localhost:5173"
                    )
                    .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                    .allowedHeaders("*")
                    .allowCredentials(true);
        }
    }
}
