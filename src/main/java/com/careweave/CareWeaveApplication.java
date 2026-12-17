package com.careweave;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CareWeaveApplication {

    public static void main(String[] args) {
        SpringApplication.run(CareWeaveApplication.class, args);
    }
}
