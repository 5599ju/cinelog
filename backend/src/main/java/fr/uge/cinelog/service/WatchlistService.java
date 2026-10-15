package fr.uge.cinelog.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.dto.WatchlistDto;
import fr.uge.cinelog.model.Watchlist;
import fr.uge.cinelog.model.WatchlistStatus;
import fr.uge.cinelog.repository.UserRepository;
import fr.uge.cinelog.repository.TitleRepository;
import fr.uge.cinelog.repository.WatchlistRepository;

// Opérations sur la watchlist d'un utilisateur
@Service
@Transactional
public class WatchlistService {
	private final WatchlistRepository watchlistRepository;
	private final UserRepository userRepository;
	private final TitleRepository titleRepository;

	public WatchlistService(WatchlistRepository watchlistRepository, UserRepository userRepository,
			TitleRepository titleRepository) {
		this.watchlistRepository = watchlistRepository;
		this.userRepository = userRepository;
		this.titleRepository = titleRepository;
	}

	@Transactional(readOnly = true)
	public List<WatchlistDto> list(long userId) {
		if (!userRepository.existsById(userId)) {
			throw new NoSuchElementException("utilisateur inconnu : " + userId);
		}
		return watchlistRepository.findByUser_IdOrderByAddedAtDesc(userId).stream()
				.map(WatchlistDto::from)
				.toList();
	}

	public WatchlistDto add(long userId, long titleId, WatchlistStatus status) {
		Objects.requireNonNull(status);
		var user = userRepository.findById(userId)
				.orElseThrow(() -> new NoSuchElementException("utilisateur inconnu : " + userId));
		var title = titleRepository.findById(titleId)
				.orElseThrow(() -> new NoSuchElementException("titre inconnu : " + titleId));
		if (watchlistRepository.findByUser_IdAndTitle_Id(userId, titleId).isPresent()) {
			throw new IllegalStateException("titre déjà dans la watchlist : " + titleId);
		}
		return WatchlistDto.from(watchlistRepository.save(new Watchlist(user, title, status)));
	}

	public WatchlistDto changeStatus(long userId, long titleId, WatchlistStatus status) {
		var entry = entry(userId, titleId);
		entry.changeStatus(status);
		return WatchlistDto.from(entry);
	}

	public WatchlistDto rate(long userId, long titleId, int stars) {
		var entry = entry(userId, titleId);
		entry.rate(stars);
		return WatchlistDto.from(entry);
	}

	public void remove(long userId, long titleId) {
		watchlistRepository.delete(entry(userId, titleId));
	}

	private Watchlist entry(long userId, long titleId) {
		return watchlistRepository.findByUser_IdAndTitle_Id(userId, titleId)
				.orElseThrow(() -> new NoSuchElementException("titre absent de la watchlist : " + titleId));
	}
}
