package fr.uge.cinelog.title.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TitleTypeTest {

	@Test
	void hasTwoTypes() {
		assertEquals(2, TitleType.values().length);
	}

	@Test
	void valueOfFindsType() {
		assertEquals(TitleType.MOVIE, TitleType.valueOf("MOVIE"));
		assertEquals(TitleType.SERIE, TitleType.valueOf("SERIE"));
	}
}
