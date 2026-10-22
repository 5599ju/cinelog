package fr.uge.cinelog.title.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class TitleTest {

	@Test
	void newTitleIsNotFetchedFromTmdb() {
		var title = new Title();
		assertNull(title.getSynopsis());
		assertNull(title.getPosterUrl());
		assertNull(title.getTmdbFetchedAt());
	}

	@Test
	void applyTmdbFillsFields() {
		var title = new Title();
		title.applyTmdb("Un hacker découvre la Matrice", "poster.jpg", "US");
		assertEquals("Un hacker découvre la Matrice", title.getSynopsis());
		assertEquals("poster.jpg", title.getPosterUrl());
		assertEquals("US", title.getCountry());
		assertNotNull(title.getTmdbFetchedAt());
	}
}
