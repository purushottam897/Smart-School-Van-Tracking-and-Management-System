package com.schoolvan.tracking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SchoolVanTrackingApplication {

    public static void main(String[] args) {
        SpringApplication.run(SchoolVanTrackingApplication.class, args);
    }
}
