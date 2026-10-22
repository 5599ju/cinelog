package fr.uge.cinelog.person.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class PersonTest {

	@Test
	void newPersonHasNoPhoto() {
		assertNull(new Person().getPhotoUrl());
	}

	@Test
	void setPhotoUrlChangesPhoto() {
		var person = new Person();
		person.setPhotoUrl("photo.jpg");
		assertEquals("photo.jpg", person.getPhotoUrl());
	}
}
