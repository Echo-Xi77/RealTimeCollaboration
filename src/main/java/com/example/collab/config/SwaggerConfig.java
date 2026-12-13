package com.example.collab.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI collabOpenApi() {
        return new OpenAPI().info(new Info()
                .title("团队项目协作管理系统 API")
                .version("1.0.0")
                .description("RealTimeCollaboration 后端接口文档"));
    }
}
