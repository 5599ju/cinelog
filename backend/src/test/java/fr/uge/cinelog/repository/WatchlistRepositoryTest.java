package fr.uge.cinelog.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.model.AppUser;
import fr.uge.cinelog.model.Watchlist;
import fr.uge.cinelog.model.WatchlistStatus;

// Vérifie le mapping JPA de watchlist (clé composée, @MapsId) et les requêtes
// @Transactional : tout est annulé à la fin de chaque test
@SpringBootTest(properties = "tmdb.enrich-on-read=false")
@Transactional
class WatchlistRepositoryTest {
	private static final long MATRIX = 133093;
	private static final long INCEPTION = 1375666;

	@Autowired WatchlistRepository watchlistRepository;
	@Autowired AppUserRepository appUserRepository;
	@Autowired TitleRepository titleRepository;

	private Watchlist add(AppUser user, long titleId, WatchlistStatus status) {
		var title = titleRepository.findById(titleId).orElseThrow();
		return watchlistRepository.saveAndFlush(new Watchlist(user, title, status));
	}

	@Test
	void saveAndFindByUserAndTitle() {
		var user = appUserRepository.saveAndFlush(new AppUser("test-julie"));
		add(user, MATRIX, WatchlistStatus.TO_WATCH);
		var found = watchlistRepository.findByUser_IdAndTitle_Id(user.getId(), MATRIX).orElseThrow();
		assertEquals(WatchlistStatus.TO_WATCH, found.getStatus());
		assertEquals("The Matrix", found.getTitle().getTitle());
	}

	@Test
	void findByUserNewestFirst() {
		var user = appUserRepository.saveAndFlush(new AppUser("test-julie"));
		add(user, MATRIX, WatchlistStatus.TO_WATCH);
		add(user, INCEPTION, WatchlistStatus.WATCHING);
		var titles = watchlistRepository.findByUser_IdOrderByAddedAtDesc(user.getId()).stream()
				.map(w -> w.getTitle().getTitle())
				.toList();
		assertEquals(List.of("Inception", "The Matrix"), titles);
	}

	@Test
	void otherUserSeesNothing() {
		var julie = appUserRepository.saveAndFlush(new AppUser("test-julie"));
		var scander = appUserRepository.saveAndFlush(new AppUser("test-scander"));
		add(julie, MATRIX, WatchlistStatus.TO_WATCH);
		assertTrue(watchlistRepository.findByUser_IdOrderByAddedAtDesc(scander.getId()).isEmpty());
		assertTrue(watchlistRepository.findByUser_IdAndTitle_Id(scander.getId(), MATRIX).isEmpty());
	}

	@Test
	void statusAndRatingArePersisted() {
		var user = appUserRepository.saveAndFlush(new AppUser("test-julie"));
		var entry = add(user, MATRIX, WatchlistStatus.TO_WATCH);
		entry.changeStatus(WatchlistStatus.WATCHED);
		entry.rate(4);
		watchlistRepository.saveAndFlush(entry);
		var found = watchlistRepository.findByUser_IdAndTitle_Id(user.getId(), MATRIX).orElseThrow();
		assertEquals(WatchlistStatus.WATCHED, found.getStatus());
		assertEquals(4, found.getRating());
	}
}
