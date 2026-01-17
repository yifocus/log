package com.logviewer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LogViewerApplication {

    public static void main(String[] args) {
        SpringApplication.run(LogViewerApplication.class, args);
        System.out.println("========================================");
        System.out.println("Log Viewer Application Started!");
        System.out.println("Access URL: http://localhost:8080");
        System.out.println("H2 Console: http://localhost:8080/h2-console");
        System.out.println("========================================");
    }
}
