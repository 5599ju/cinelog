package fr.uge.cinelog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.domain.Title;
import fr.uge.cinelog.domain.TitleType;
import fr.uge.cinelog.persistence.repository.GenreRepository;
import fr.uge.cinelog.persistence.repository.PersonRepository;
import fr.uge.cinelog.persistence.repository.TitleRepository;
import fr.uge.cinelog.service.CatalogService;

// Tests sur la base db/cinelog.mv.db, que les données importées par
// scripts/import-imdb.sql sont bien lues par le back.
// Lancer ./mvnw test -Dtest=ImportedDataTests

@SpringBootTest(properties = "tmdb.enrich-on-read=false")   // pas d'appel TMDb pendant les tests
@Transactional
class ImportedDataTests {
	@Autowired CatalogService catalogService;
	@Autowired PersonRepository personRepository;
	@Autowired TitleRepository titleRepository;
	@Autowired GenreRepository genreRepository;

	@Test
	void catalogIsNotEmpty() {
		assertTrue(titleRepository.count() > 100_000);
		assertEquals(28, genreRepository.count());
	}

	@Test
	void MovieById() {
		var matrix = catalogService.findById(133093).orElseThrow();
		assertEquals("The Matrix", matrix.title());
		assertEquals(TitleType.MOVIE, matrix.type());
		assertEquals(1999, matrix.releaseYear());
		assertEquals(136, matrix.duration());
		assertEquals(List.of("Action", "Sci-Fi"), matrix.genres());
	}

	@Test
	void MovieByTitleIgnoresCase() {
		assertTrue(catalogService.findByTitle("the matrix").stream().anyMatch(t -> t.id() == 133093));
	}

	@Test
	void MovieHasDirectorsAndActors() {
		var matrix = catalogService.findById(133093).orElseThrow();
		assertEquals(2, matrix.directors().size());
		assertTrue(matrix.directors().containsAll(List.of("Lana Wachowski", "Lilly Wachowski")));
		assertEquals("Keanu Reeves", matrix.actors().get(0));
		assertTrue(matrix.actors().containsAll(List.of("Laurence Fishburne", "Carrie-Anne Moss")));
	}

	@Test
	void PersonAndRelatedMovies() {
		var nolan = personRepository.findByNameIgnoreCase("christopher nolan");
		assertEquals(1, nolan.size());
		assertEquals(634240L, nolan.get(0).getId());
		var titles = titleRepository.findDistinctByCredits_Person_Id(634240L).stream().map(Title::getTitle).toList();
		assertTrue(titles.containsAll(List.of("Inception", "Interstellar", "The Dark Knight")), titles::toString);
	}

	@Test
	void unknownTitleIsEmpty() {
		assertTrue(catalogService.findById(1).isEmpty());
	}
}
