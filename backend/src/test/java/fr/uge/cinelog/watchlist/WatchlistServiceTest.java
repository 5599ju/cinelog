package fr.uge.cinelog.watchlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import fr.uge.cinelog.user.User;
import fr.uge.cinelog.user.UserRepository;
import fr.uge.cinelog.watchlist.model.WatchlistStatus;

// Tests sur la vraie base H2 : @Transactional annule tout à la fin de chaque test.
// L'application doit être arrêtée.
@SpringBootTest(properties = "cinelog.startup.complete-data=false")
@Transactional
class WatchlistServiceTest {
	private static final long MATRIX = 133093;
	private static final long INCEPTION = 1375666;

	@Autowired WatchlistService watchlistService;
	@Autowired WatchlistRepository watchlistRepository;
	@Autowired UserRepository userRepository;

	private long userId;

	@BeforeEach
	void createUser() {
		userId = userRepository.saveAndFlush(new User("test-service")).getId();
	}

	// Vérifie que l'appel est rejeté avec ce code HTTP.
	private static void assertStatus(HttpStatus expected, Executable call) {
		var e = assertThrows(ResponseStatusException.class, call);
		assertEquals(expected, e.getStatusCode());
	}

	@Test
	void addThenList() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		watchlistService.add(userId, INCEPTION, WatchlistStatus.WATCHING);
		var titles = watchlistService.list(userId).stream().map(w -> w.title()).toList();
		assertEquals(List.of("Inception", "The Matrix"), titles);
	}

	@Test
	void addTwiceIsRejected() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		assertStatus(HttpStatus.CONFLICT, () -> watchlistService.add(userId, MATRIX, WatchlistStatus.WATCHED));
	}

	@Test
	void addUnknownUserOrTitleIsRejected() {
		assertStatus(HttpStatus.NOT_FOUND, () -> watchlistService.add(-1, MATRIX, WatchlistStatus.TO_WATCH));
		assertStatus(HttpStatus.NOT_FOUND, () -> watchlistService.add(userId, -1, WatchlistStatus.TO_WATCH));
	}

	@Test
	void addWithoutStatusIsRejected() {
		assertStatus(HttpStatus.BAD_REQUEST, () -> watchlistService.add(userId, MATRIX, null));
	}

	@Test
	void changeStatusRateAndWatchedDate() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		watchlistService.changeStatus(userId, MATRIX, WatchlistStatus.WATCHED);
		watchlistService.rate(userId, MATRIX, 5);
		var lastWeek = LocalDate.now().minusDays(7);
		var dto = watchlistService.changeWatchedDate(userId, MATRIX, lastWeek);
		assertEquals(WatchlistStatus.WATCHED, dto.status());
		assertEquals(5, dto.rating());
		assertEquals(lastWeek.atStartOfDay(), dto.watchedAt());
	}

	@Test
	void rateOutOfRangeIsRejected() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.WATCHED);
		assertStatus(HttpStatus.BAD_REQUEST, () -> watchlistService.rate(userId, MATRIX, 6));
	}

	@Test
	void rateOrDateOfUnwatchedTitleIsRejected() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		assertStatus(HttpStatus.CONFLICT, () -> watchlistService.rate(userId, MATRIX, 4));
		assertStatus(HttpStatus.CONFLICT,
				() -> watchlistService.changeWatchedDate(userId, MATRIX, LocalDate.now().minusDays(1)));
	}

	@Test
	void futureWatchedDateIsRejected() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.WATCHED);
		assertStatus(HttpStatus.BAD_REQUEST,
				() -> watchlistService.changeWatchedDate(userId, MATRIX, LocalDate.now().plusDays(1)));
	}

	@Test
	void removeDeletesTheRow() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		watchlistService.remove(userId, MATRIX);
		watchlistRepository.flush();
		assertTrue(watchlistRepository.findByUser_IdAndTitle_Id(userId, MATRIX).isEmpty());
		assertTrue(watchlistService.list(userId).isEmpty());
	}

	@Test
	void removeAbsentTitleIsRejected() {
		assertStatus(HttpStatus.NOT_FOUND, () -> watchlistService.remove(userId, MATRIX));
	}

	@Test
	void listOfUnknownUserIsRejected() {
		assertStatus(HttpStatus.NOT_FOUND, () -> watchlistService.list(-1));
	}
}
