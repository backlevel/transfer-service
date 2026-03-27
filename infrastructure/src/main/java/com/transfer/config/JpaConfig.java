package com.transfer.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EntityScan(basePackages = {
        "com.transfer.account.entity",
        "com.transfer.transaction.entity"
})
@EnableJpaRepositories(basePackages = {
        "com.transfer.persistence.account",
        "com.transfer.persistence.transaction"
})
public class JpaConfig {
}
