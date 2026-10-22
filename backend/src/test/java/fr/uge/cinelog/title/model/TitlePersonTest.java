package fr.uge.cinelog.title.model;

import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class TitlePersonTest {

	@Test
	void newPersonIsEmpty() {
		var person = new TitlePerson();
		assertNull(person.getTitle());
		assertNull(person.getPerson());
		assertNull(person.getOrdering());
	}
}
