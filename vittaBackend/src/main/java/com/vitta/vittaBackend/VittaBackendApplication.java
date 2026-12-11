package com.vitta.vittaBackend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class VittaBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(VittaBackendApplication.class, args);
	}

}
