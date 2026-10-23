package fr.uge.cinelog.user;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

	@Test
	void newUserIsInitialized() {
		var user = new User("julie");
		assertEquals("julie", user.getPseudo());
		assertNotNull(user.getCreatedAt());
		assertNull(user.getId());
	}

	@Test
	void nullPseudoIsRejected() {
		assertThrows(NullPointerException.class, () -> new User(null));
	}

	@Test
	void createdAtIsNowInUtc() {
		var before = LocalDateTime.now(ZoneOffset.UTC);
		var user = new User("alice");
		var after = LocalDateTime.now(ZoneOffset.UTC);

		assertFalse(user.getCreatedAt().isBefore(before));
		assertFalse(user.getCreatedAt().isAfter(after));
	}
}
