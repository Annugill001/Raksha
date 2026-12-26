package com.raksha;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RakshaApplication {
    public static void main(String[] args) {
        SpringApplication.run(RakshaApplication.class, args);
    }
}
