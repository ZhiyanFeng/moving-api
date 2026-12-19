package com.lycheetech.movingapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MovingApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(MovingApiApplication.class, args);
	}

}
