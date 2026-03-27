package com.transfer.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("송금 서비스 API")
                        .description("계좌 등록/삭제, 입금, 출금, 이체, 거래내역 조회 API")
                        .version("v1.0.0")
                        .contact(new Contact().name("Transfer Service")));
    }
}
