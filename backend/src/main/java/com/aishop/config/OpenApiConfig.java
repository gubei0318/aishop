package com.aishop.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile({"dev", "local", "test"})
public class OpenApiConfig {
    @Bean
    public OpenAPI aishopOpenApi() {
        return new OpenAPI().info(new Info()
                .title("AI小铺 API")
                .version("1.0.0")
                .description("AI小铺数字商品自动发货平台接口文档（仅非 prod 环境开放）"));
    }
}
