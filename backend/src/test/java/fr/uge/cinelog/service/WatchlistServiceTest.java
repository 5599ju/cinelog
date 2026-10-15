package fr.uge.cinelog.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.dto.WatchlistEntryDto;
import fr.uge.cinelog.model.AppUser;
import fr.uge.cinelog.model.WatchlistStatus;
import fr.uge.cinelog.repository.AppUserRepository;

// @Transactional : tout est annulé à la fin de chaque test
@SpringBootTest(properties = "tmdb.enrich-on-read=false")
@Transactional
class WatchlistServiceTest {
	private static final long MATRIX = 133093;
	private static final long INCEPTION = 1375666;
	private static final long UNKNOWN = -1;

	@Autowired WatchlistService watchlistService;
	@Autowired AppUserRepository appUserRepository;

	private long userId;

	@BeforeEach
	void createUser() {
		userId = appUserRepository.saveAndFlush(new AppUser("test-julie")).getId();
	}

	@Test
	void addReturnsEntry() {
		var entry = watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		assertEquals(MATRIX, entry.titleId());
		assertEquals("The Matrix", entry.title());
		assertEquals(WatchlistStatus.TO_WATCH, entry.status());
		assertNotNull(entry.addedAt());
	}

	@Test
	void addWatchedSetsWatchedAt() {
		assertNotNull(watchlistService.add(userId, MATRIX, WatchlistStatus.WATCHED).watchedAt());
	}

	@Test
	void addTwiceIsRejected() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		assertThrows(IllegalStateException.class, () -> watchlistService.add(userId, MATRIX, WatchlistStatus.WATCHED));
	}

	@Test
	void addUnknownUserOrTitleIsRejected() {
		assertThrows(NoSuchElementException.class, () -> watchlistService.add(UNKNOWN, MATRIX, WatchlistStatus.TO_WATCH));
		assertThrows(NoSuchElementException.class, () -> watchlistService.add(userId, UNKNOWN, WatchlistStatus.TO_WATCH));
	}

	@Test
	void listNewestFirst() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		watchlistService.add(userId, INCEPTION, WatchlistStatus.WATCHING);
		var titles = watchlistService.list(userId).stream().map(WatchlistEntryDto::title).toList();
		assertEquals(List.of("Inception", "The Matrix"), titles);
	}

	@Test
	void listUnknownUserIsRejected() {
		assertThrows(NoSuchElementException.class, () -> watchlistService.list(UNKNOWN));
	}

	@Test
	void changeStatusThenRate() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		watchlistService.changeStatus(userId, MATRIX, WatchlistStatus.WATCHED);
		watchlistService.rate(userId, MATRIX, 4);
		var entry = watchlistService.list(userId).getFirst();
		assertEquals(WatchlistStatus.WATCHED, entry.status());
		assertEquals(4, entry.rating());
		assertNotNull(entry.watchedAt());
		assertNotNull(entry.ratedAt());
	}

	@Test
	void rateNotWatchedOrOutOfRangeIsRejected() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		assertThrows(IllegalStateException.class, () -> watchlistService.rate(userId, MATRIX, 3));
		watchlistService.changeStatus(userId, MATRIX, WatchlistStatus.WATCHED);
		assertThrows(IllegalArgumentException.class, () -> watchlistService.rate(userId, MATRIX, 6));
	}

	@Test
	void changeStatusOfAbsentTitleIsRejected() {
		assertThrows(NoSuchElementException.class,
				() -> watchlistService.changeStatus(userId, MATRIX, WatchlistStatus.WATCHED));
	}

	@Test
	void removeDeletesEntry() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		watchlistService.remove(userId, MATRIX);
		assertTrue(watchlistService.list(userId).isEmpty());
		assertThrows(NoSuchElementException.class, () -> watchlistService.remove(userId, MATRIX));
	}
}
