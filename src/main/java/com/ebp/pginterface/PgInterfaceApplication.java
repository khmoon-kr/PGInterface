package com.ebp.pginterface;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PgInterfaceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PgInterfaceApplication.class, args);
    }
}
