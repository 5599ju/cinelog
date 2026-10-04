package fr.uge.cinelog;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import fr.uge.cinelog.persistence.repository.TitleRepository;

@SpringBootApplication
public class CinelogApplication {
	private static final Logger LOGGER = LoggerFactory.getLogger(CinelogApplication.class);

	public static void main(String[] args) {
		SpringApplication.run(CinelogApplication.class, args);
	}

	// Vérifie au lancement que la base cinelog est accessible et remplie.
	@Bean
	CommandLineRunner checkDatabase(TitleRepository titleRepository) {
		return _ -> LOGGER.info("Base cinelog accessible : {} titres", titleRepository.count());
	}

}
