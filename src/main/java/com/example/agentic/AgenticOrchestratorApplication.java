package com.example.agentic;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class AgenticOrchestratorApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgenticOrchestratorApplication.class, args);
    }

}
