package edu.northstar.school;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SchoolApiApplication {
    public static void main(String[] args) { SpringApplication.run(SchoolApiApplication.class, args); }
}
