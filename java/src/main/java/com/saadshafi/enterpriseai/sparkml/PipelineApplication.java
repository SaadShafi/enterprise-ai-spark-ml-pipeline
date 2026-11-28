package com.saadshafi.enterpriseai.sparkml;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the Scalable ML Pipeline on Spark (Lakehouse) enterprise service.
 *
 * <p>Hexagonal architecture: {@code domain} (pure Java), {@code application} (use cases)
 * and {@code adapter} (web, ML client, audit), wired together in {@code config}.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PipelineApplication {

    public static void main(String[] args) {
        SpringApplication.run(PipelineApplication.class, args);
    }
}
