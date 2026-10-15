package fr.uge.cinelog.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class UserTest {

	@Test
	void newUserKeepsPseudo() {
		var user = new User("julie");
		assertEquals("julie", user.getPseudo());
		assertNotNull(user.getCreatedAt());
		assertNull(user.getId());
	}

	@Test
	void nullPseudoIsRejected() {
		assertThrows(NullPointerException.class, () -> new User(null));
	}
}
