package com.captureanywhere.hub;

import org.springframework.boot.SpringApplication;

public class TestHubApplication {

	public static void main(String[] args) {
		SpringApplication.from(HubApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
