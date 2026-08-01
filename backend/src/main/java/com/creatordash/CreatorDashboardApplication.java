package com.creatordash;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CreatorDashboardApplication {

    public static void main(String[] args) {
        SpringApplication.run(CreatorDashboardApplication.class, args);
    }
}
