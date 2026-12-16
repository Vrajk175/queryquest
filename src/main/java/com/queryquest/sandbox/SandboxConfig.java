package com.queryquest.sandbox;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the sandbox classes into Spring.
 *
 * The sandbox connection pool is deliberately NOT exposed as a DataSource bean.
 * If it were, Spring Boot would stop auto-configuring the main app DataSource
 * (used by JPA and Flyway). Only QueryRunner can reach the sandbox database.
 */
@Configuration
public class SandboxConfig {

    @Bean
    public QueryRunner queryRunner(SandboxProperties props) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("sandbox-pool");
        config.setJdbcUrl(props.url());
        config.setUsername(props.username());
        config.setPassword(props.password());
        config.setMaximumPoolSize(props.poolSize());
        config.setReadOnly(true);
        // QueryRunner.close() is called automatically on shutdown and closes this pool
        return new QueryRunner(new HikariDataSource(config), props.timeoutSeconds(), props.maxRows());
    }

    @Bean
    public QueryValidator queryValidator(SandboxProperties props) {
        return new QueryValidator(props.maxQueryLength());
    }

    @Bean
    public ResultComparator resultComparator() {
        return new ResultComparator();
    }
}
