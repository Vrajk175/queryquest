package com.queryquest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class QueryQuestApplication {

    public static void main(String[] args) {
        SpringApplication.run(QueryQuestApplication.class, args);
    }
}
