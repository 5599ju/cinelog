package fr.uge.cinelog.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AppUserTest {

	@Test
	void keepsPseudo() {
		assertEquals("julie", new AppUser("julie").getPseudo());
	}

	@Test
	void idIsNullBeforeSave() {
		assertNull(new AppUser("julie").getId());
	}

	@Test
	void rejectsNullPseudo() {
		assertThrows(NullPointerException.class, () -> new AppUser(null));
	}

	@Test
	void rejectsBlankPseudo() {
		assertThrows(IllegalArgumentException.class, () -> new AppUser("   "));
	}

	@Test
	void rejectsTooLongPseudo() {
		assertThrows(IllegalArgumentException.class, () -> new AppUser("a".repeat(51)));
	}

	@Test
	void acceptsPseudoOfMaxLength() {
		assertEquals(50, new AppUser("a".repeat(50)).getPseudo().length());
	}
}
