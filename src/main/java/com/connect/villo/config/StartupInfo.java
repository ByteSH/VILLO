package com.connect.villo.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Runs once, after the application context is fully started
 * and the datasource is initialised.
 */
@Slf4j
@Component
public class StartupInfo implements CommandLineRunner {

    private final String datasourceUrl;

    public StartupInfo(@Value("${spring.datasource.url}") String datasourceUrl) {
        this.datasourceUrl = datasourceUrl;
    }

    @Override
    public void run(String... args) {
        log.info("VILLO is up | datasource = {}", datasourceUrl);
    }
}
