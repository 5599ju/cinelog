package fr.uge.cinelog.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.dto.WatchlistEntryDto;
import fr.uge.cinelog.model.Watchlist;
import fr.uge.cinelog.model.WatchlistStatus;
import fr.uge.cinelog.repository.AppUserRepository;
import fr.uge.cinelog.repository.TitleRepository;
import fr.uge.cinelog.repository.WatchlistRepository;

// Opérations sur la watchlist d'un utilisateur
@Service
@Transactional
public class WatchlistService {
	private final WatchlistRepository watchlistRepository;
	private final AppUserRepository appUserRepository;
	private final TitleRepository titleRepository;

	public WatchlistService(WatchlistRepository watchlistRepository, AppUserRepository appUserRepository,
			TitleRepository titleRepository) {
		this.watchlistRepository = watchlistRepository;
		this.appUserRepository = appUserRepository;
		this.titleRepository = titleRepository;
	}

	@Transactional(readOnly = true)
	public List<WatchlistEntryDto> list(long userId) {
		if (!appUserRepository.existsById(userId)) {
			throw new NoSuchElementException("utilisateur inconnu : " + userId);
		}
		return watchlistRepository.findByUser_IdOrderByAddedAtDesc(userId).stream()
				.map(WatchlistEntryDto::from)
				.toList();
	}

	public WatchlistEntryDto add(long userId, long titleId, WatchlistStatus status) {
		Objects.requireNonNull(status);
		var user = appUserRepository.findById(userId)
				.orElseThrow(() -> new NoSuchElementException("utilisateur inconnu : " + userId));
		var title = titleRepository.findById(titleId)
				.orElseThrow(() -> new NoSuchElementException("titre inconnu : " + titleId));
		if (watchlistRepository.findByUser_IdAndTitle_Id(userId, titleId).isPresent()) {
			throw new IllegalStateException("titre déjà dans la watchlist : " + titleId);
		}
		// La clé est déjà remplie : save() fait un merge et renvoie l'instance gérée.
		return WatchlistEntryDto.from(watchlistRepository.save(new Watchlist(user, title, status)));
	}

	// Pas de save() : l'entité est gérée, Hibernate écrit le changement en fin de transaction.
	public WatchlistEntryDto changeStatus(long userId, long titleId, WatchlistStatus status) {
		var entry = entry(userId, titleId);
		entry.changeStatus(status);
		return WatchlistEntryDto.from(entry);
	}

	public WatchlistEntryDto rate(long userId, long titleId, int stars) {
		var entry = entry(userId, titleId);
		entry.rate(stars);
		return WatchlistEntryDto.from(entry);
	}

	public void remove(long userId, long titleId) {
		watchlistRepository.delete(entry(userId, titleId));
	}

	private Watchlist entry(long userId, long titleId) {
		return watchlistRepository.findByUser_IdAndTitle_Id(userId, titleId)
				.orElseThrow(() -> new NoSuchElementException("titre absent de la watchlist : " + titleId));
	}
}
