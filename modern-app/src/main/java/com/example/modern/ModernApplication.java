package com.example.modern;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.docs.Documenter;

@SpringBootApplication
public class ModernApplication {

    public static void main(String[] args) {
        SpringApplication.run(ModernApplication.class, args);
    }

    // Generate module documentation on startup (dev profile only)
    // @Bean
    // Documenter documenter(ApplicationModules modules) {
    //     return new Documenter(modules);
    // }
}