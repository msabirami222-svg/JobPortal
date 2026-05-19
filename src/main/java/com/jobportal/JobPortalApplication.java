package com.jobportal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class JobPortalApplication {
    public static void main(String[] args) {
        SpringApplication.run(JobPortalApplication.class, args);
        System.out.println("========================================");
        System.out.println("Job Portal Backend Started Successfully!");
        System.out.println("========================================");
    }
}