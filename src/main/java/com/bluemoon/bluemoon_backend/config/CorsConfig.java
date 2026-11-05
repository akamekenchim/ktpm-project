package com.bluemoon.bluemoon_backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    // Origin của frontend, đổi trong application.properties khi cần (không phải sửa code):
    // app.cors.allowed-origins=http://localhost:5173
    @Value("${app.cors.allowed-origins:http://localhost:5173,http://localhost:3000}")
    private String[] allowedOrigins;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                // Mặc định Spring chỉ cho GET, HEAD, POST. UserAccountController có PUT và PATCH
                // nên phải khai báo đủ, nếu không trình duyệt báo lỗi CORS khi gọi chúng
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }
}