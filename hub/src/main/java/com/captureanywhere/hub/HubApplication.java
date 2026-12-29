package com.captureanywhere.hub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/** Without this exclusion, Spring Boot creates a default user and writes its password in the logs. */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class HubApplication {

	public static void main(String[] args) {
		SpringApplication.run(HubApplication.class, args);
	}

}
