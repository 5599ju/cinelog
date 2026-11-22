package fr.uge.cinelog.watchlist.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.user.User;


class WatchlistTest {

	@Test
	void newEntryKeepsStatus() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.TO_WATCH);
		assertEquals(WatchlistStatus.TO_WATCH, entry.getStatus());
		assertNotNull(entry.getAddedAt());
		assertNull(entry.getWatchedAt());
		assertNull(entry.getRating());
	}

	@Test
	void nullStatusIsRejected() {
		assertThrows(NullPointerException.class,
				() -> new Watchlist(new User("julie"), new Title(), null));
	}

	@Test
	void watchedSetsWatchedAt() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.TO_WATCH);
		entry.changeStatus(WatchlistStatus.WATCHED);
		assertEquals(WatchlistStatus.WATCHED, entry.getStatus());
		assertNotNull(entry.getWatchedAt());
	}

	@Test
	void rateWatchedEntry() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.WATCHED);
		entry.rate(4);
		assertEquals(4, entry.getRating());
		assertNotNull(entry.getRatedAt());
	}

	@Test
	void ratingOutOfRangeIsRejected() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.WATCHED);
		assertThrows(IllegalArgumentException.class, () -> entry.rate(0));
		assertThrows(IllegalArgumentException.class, () -> entry.rate(6));
	}

	@Test
	void rateNotWatchedIsRejected() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.TO_WATCH);
		assertThrows(IllegalStateException.class, () -> entry.rate(3));
	}

	@Test
	void changeWatchedDateToPastDay() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.WATCHED);
		var lastWeek = LocalDate.now().minusDays(7);
		entry.changeWatchedDate(lastWeek);
		assertEquals(lastWeek.atStartOfDay(), entry.getWatchedAt());
	}

	@Test
	void changeWatchedDateAcceptsToday() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.WATCHED);
		entry.changeWatchedDate(LocalDate.now());
		assertEquals(LocalDate.now().atStartOfDay(), entry.getWatchedAt());
	}

	@Test
	void futureWatchedDateIsRejected() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.WATCHED);
		assertThrows(IllegalArgumentException.class, () -> entry.changeWatchedDate(LocalDate.now().plusDays(1)));
	}

	@Test
	void watchedDateOfNotWatchedIsRejected() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.TO_WATCH);
		assertThrows(IllegalStateException.class, () -> entry.changeWatchedDate(LocalDate.now()));
	}

	@Test
	void nullWatchedDateIsRejected() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.WATCHED);
		assertThrows(NullPointerException.class, () -> entry.changeWatchedDate(null));
	}

	// Repasser en "TO_WATCH" ou "WATCHING" efface la date de visionnage
	@Test
	void backToWatchClearsWatchedAt() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.WATCHED);
		entry.changeStatus(WatchlistStatus.TO_WATCH);
		assertNull(entry.getWatchedAt());
	}

	@Test
	void backToWatchingClearsWatchedAt() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.WATCHED);
		entry.changeStatus(WatchlistStatus.WATCHING);
		assertNull(entry.getWatchedAt());
	}

	// Deja WATCHED puis remis en "WATCHED" on garde la date qu'on a choisi
	@Test
	void watchedAgainKeepsTheDate() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.WATCHED);
		entry.changeWatchedDate(LocalDate.now().minusDays(3));
		entry.changeStatus(WatchlistStatus.WATCHED);
		assertEquals(LocalDate.now().minusDays(3).atStartOfDay(), entry.getWatchedAt());
	}

	// "WATCHED" -> "TO_WATCH" -> "WATCHED" nouvelle date
	@Test
	void watchedAfterToWatchGetsANewDate() {
		var entry = new Watchlist(new User("julie"), new Title(), WatchlistStatus.WATCHED);
		entry.changeWatchedDate(LocalDate.now().minusDays(3));
		entry.changeStatus(WatchlistStatus.TO_WATCH);
		entry.changeStatus(WatchlistStatus.WATCHED);
		assertEquals(LocalDate.now(), entry.getWatchedAt().toLocalDate());
	}
}
