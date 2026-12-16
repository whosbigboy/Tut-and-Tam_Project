package com.whosbigboy.tutandtam;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class TutAndTamApplication {

    public static void main(String[] args) {
        SpringApplication.run(TutAndTamApplication.class, args);
    }
}
