package fr.uge.cinelog.title.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TitleTest {

	@Test
	void newTitleIsNotFetchedFromTmdb() {
		var title = new Title();
		assertNull(title.getSynopsis());
		assertNull(title.getPosterUrl());
		assertFalse(title.isTmdbFetched());
	}

	@Test
	void applyTmdbFillsFields() {
		var title = new Title();
		title.applyTmdb("Un hacker découvre la Matrice", "poster.jpg", "US");
		assertEquals("Un hacker découvre la Matrice", title.getSynopsis());
		assertEquals("poster.jpg", title.getPosterUrl());
		assertEquals("US", title.getCountry());
		assertTrue(title.isTmdbFetched());
	}
}
