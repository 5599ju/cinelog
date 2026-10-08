package fr.uge.cinelog.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

// Appels HTTP de bout en bout (contrôleur -> service -> base -> JSON), sans démarrer
// de serveur : vérifie notamment que la sérialisation JSON (Jackson) fonctionne.
@SpringBootTest(properties = "tmdb.enrich-on-read=false")   // pas d'appel TMDb pendant les tests
@AutoConfigureMockMvc
class TitleControllerTests {
	@Autowired MockMvc mvc;

	@Test
	void titleByIdIsSerializedAsJson() throws Exception {
		mvc.perform(get("/api/titles/133093"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("The Matrix"))
				.andExpect(jsonPath("$.type").value("MOVIE"))
				.andExpect(jsonPath("$.genres[0]").value("Action"));
	}

	@Test
	void unknownTitleIs404() throws Exception {
		mvc.perform(get("/api/titles/1")).andExpect(status().isNotFound());
	}

	@Test
	void searchByTitle() throws Exception {
		mvc.perform(get("/api/titles").param("title", "the matrix"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == 133093)]").exists());
	}
}
