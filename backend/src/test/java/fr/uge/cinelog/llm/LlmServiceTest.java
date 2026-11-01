package fr.uge.cinelog.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import fr.uge.cinelog.title.TitleDto;
import fr.uge.cinelog.title.model.TitleType;

// Sans Qwen : un faux moteur renvoie le message reçu, pour vérifier ce qui lui est envoyé.
class LlmServiceTest {
	private final LlmService service = new LlmService((system, message, grammar) -> message, null, null);

	@Test
	void askSendsTheQuestionAlone() {
		var answer = service.ask("  Qui a réalisé Inception ?  ");
		assertEquals("Qui a réalisé Inception ?", answer.answer());
		assertTrue(answer.sources().isEmpty());
	}

	@Test
	void blankOrTooLongQuestionIsRejected() {
		for (var question : new String[] { null, "  ", "x".repeat(1001) }) {
			var e = assertThrows(ResponseStatusException.class, () -> service.ask(question));
			assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
		}
	}

	@Test
	void catalogueHasOneCompactLinePerTitle() {
		var matrix = new TitleDto(133093L, "tt0133093", "The Matrix", TitleType.MOVIE, 1999, 136, 8.7,
				"A hacker learns the truth.", null, null, List.of("Action", "Sci-Fi"),
				List.of("Lana Wachowski"), List.of("Keanu Reeves", "Laurence Fishburne", "Carrie-Anne Moss", "Hugo Weaving"));
		assertEquals("""
				Catalogue :
				- The Matrix (1999, MOVIE) | Action, Sci-Fi | réal. Lana Wachowski \
				| avec Keanu Reeves, Laurence Fishburne, Carrie-Anne Moss | IMDb 8.7 | A hacker learns the truth.""",
				LlmService.catalogue(List.of(matrix)));
	}

	@Test
	void longSynopsisIsShortened() {
		var title = new TitleDto(1L, "tt0000001", "Long", TitleType.SERIE, null, null, null, "a".repeat(700),
				null, null, List.of(), List.of(), List.of());
		var line = LlmService.catalogue(List.of(title));
		assertTrue(line.contains("(?, SERIE)"));
		assertTrue(line.endsWith("a".repeat(600) + "..."));
	}

	@Test
	void emptyCatalogueIsSaid() {
		assertEquals("Catalogue : aucun titre trouvé.", LlmService.catalogue(List.of()));
	}
}
