package fr.uge.cinelog.title.model;

import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class GenreTest {

	@Test
	void newGenreIsEmpty() {
		var genre = new Genre();
		assertNull(genre.getId());
		assertNull(genre.getName());
	}
}
