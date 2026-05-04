package com.example.robopath;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RobopathApplication {

	public static void main(String[] args) {
		SpringApplication.run(RobopathApplication.class, args);
	}

}
