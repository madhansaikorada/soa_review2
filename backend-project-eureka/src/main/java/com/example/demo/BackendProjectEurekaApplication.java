package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class BackendProjectEurekaApplication {

	public static void main(String[] args) {
		SpringApplication.run(BackendProjectEurekaApplication.class, args);
	}

}
