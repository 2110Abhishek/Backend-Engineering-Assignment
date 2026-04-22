package com.assignment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GuardrailsApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(GuardrailsApiApplication.class, args);
    }

}
