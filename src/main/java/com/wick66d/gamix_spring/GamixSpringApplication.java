package com.wick66d.gamix_spring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class GamixSpringApplication {

    public static void main(String[] args) {
        SpringApplication.run(GamixSpringApplication.class, args);
    }
}
