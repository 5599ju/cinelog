package fr.uge.cinelog.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.model.Watchlist;
import fr.uge.cinelog.model.WatchlistId;

public interface WatchlistRepository extends JpaRepository<Watchlist, WatchlistId> {
	// Toute la watchlist d'un utilisateur, les derniers ajouts d'abord
	List<Watchlist> findByUser_IdOrderByAddedAtDesc(Long userId);

	// La ligne (utilisateur, titre), si le titre est dans sa watchlist
	Optional<Watchlist> findByUser_IdAndTitle_Id(Long userId, Long titleId);
}
