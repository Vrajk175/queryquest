package com.queryquest.sandbox;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Settings under "queryquest.sandbox" in application.yml. */
@ConfigurationProperties("queryquest.sandbox")
public record SandboxProperties(
        String url,
        String username,
        String password,
        @DefaultValue("3") int timeoutSeconds,
        @DefaultValue("500") int maxRows,
        @DefaultValue("5000") int maxQueryLength,
        @DefaultValue("10") int poolSize) {
}
