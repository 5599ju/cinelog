package fr.uge.cinelog.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Limit;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.model.User;
import fr.uge.cinelog.model.WatchlistStatus;
import fr.uge.cinelog.repository.TitleRepository;
import fr.uge.cinelog.repository.UserRepository;
import fr.uge.cinelog.repository.WatchlistRepository;

// Tests sur la vraie base H2 : @Transactional annule tout à la fin de chaque test.
// enrich-on-read=false : aucun appel TMDb pendant les tests. L'application doit être arrêtée.
@SpringBootTest(properties = "tmdb.enrich-on-read=false")
@Transactional
class WatchlistServiceTest {
	private static final long MATRIX = 133093;
	private static final long INCEPTION = 1375666;

	@Autowired WatchlistService watchlistService;
	@Autowired WatchlistRepository watchlistRepository;
	@Autowired UserRepository userRepository;
	@Autowired TitleRepository titleRepository;

	private long userId;

	@BeforeEach
	void createUser() {
		userId = userRepository.saveAndFlush(new User("test-service")).getId();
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
		assertThrows(IllegalStateException.class, () -> watchlistService.add(userId, MATRIX, WatchlistStatus.WATCHED));
	}

	@Test
	void addUnknownUserOrTitleIsRejected() {
		assertThrows(NoSuchElementException.class, () -> watchlistService.add(-1, MATRIX, WatchlistStatus.TO_WATCH));
		assertThrows(NoSuchElementException.class, () -> watchlistService.add(userId, -1, WatchlistStatus.TO_WATCH));
	}

	@Test
	void addWithoutEnrichmentDoesNotCallTmdb() {
		var title = titleRepository.findByTmdbFetchedAtIsNullOrderByImdbVotesDesc(Limit.of(1)).getFirst();
		watchlistService.add(userId, title.getId(), WatchlistStatus.TO_WATCH);
		assertNull(titleRepository.findById(title.getId()).orElseThrow().getTmdbFetchedAt());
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
	void removeDeletesTheRow() {
		watchlistService.add(userId, MATRIX, WatchlistStatus.TO_WATCH);
		watchlistService.remove(userId, MATRIX);
		watchlistRepository.flush();
		assertTrue(watchlistRepository.findByUser_IdAndTitle_Id(userId, MATRIX).isEmpty());
		assertTrue(watchlistService.list(userId).isEmpty());
	}

	@Test
	void removeAbsentTitleIsRejected() {
		assertThrows(NoSuchElementException.class, () -> watchlistService.remove(userId, MATRIX));
	}

	@Test
	void listOfUnknownUserIsRejected() {
		assertThrows(NoSuchElementException.class, () -> watchlistService.list(-1));
	}
}
