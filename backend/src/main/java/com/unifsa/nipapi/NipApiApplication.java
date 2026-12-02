package com.unifsa.nipapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class NipApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(NipApiApplication.class, args);
	}

}
