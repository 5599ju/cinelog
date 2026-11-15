package fr.uge.cinelog.person.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class PersonTest {

	@Test
	void newPersonHasNoPhoto() {
		assertNull(new Person().getPhotoUrl());
	}

	@Test
	void applyTmdbPhotoChangesPhoto() {
		var person = new Person();
		person.applyTmdbPhoto("photo.jpg");
		assertEquals("photo.jpg", person.getPhotoUrl());
	}

	@Test
	void applyTmdbPhotoRejectsNull() {
		assertThrows(NullPointerException.class, () -> new Person().applyTmdbPhoto(null));
	}
}
