package fr.uge.cinelog;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;


@OpenAPIDefinition(info = @Info(
		title = "CineLog API",
		version = "0.1",
		description = "API CineLog : recommandation de films et séries"
))
@SpringBootApplication
@ConfigurationPropertiesScan

public class CinelogApplication {

	public static void main(String[] args) {
		SpringApplication.run(CinelogApplication.class, args);
	}

}
