package fr.uge.cinelog.watchlist.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class WatchlistIdTest {

	@Test
	void keepsUserAndTitle() {
		var id = new WatchlistId(1L, 42L);
		assertEquals(1L, id.userId());
		assertEquals(42L, id.titleId());
	}

	@Test
	void sameIdsAreEqual() {
		assertEquals(new WatchlistId(1L, 42L), new WatchlistId(1L, 42L));
	}

	@Test
	void differentIdsAreNotEqual() {
		assertNotEquals(new WatchlistId(1L, 42L), new WatchlistId(2L, 42L));
	}
}
