package fr.uge.cinelog.watchlist;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.watchlist.model.Watchlist;
import fr.uge.cinelog.watchlist.model.WatchlistId;


public interface WatchlistRepository extends JpaRepository<Watchlist, WatchlistId> {
	// Renvoie toute la watchlist d'un utilisateur, affiche d'abord les derniers ajouts
	// @EntityGraph(attributePaths = "title") : charge les titres dans la même requête (sinon une requête par titre), chargement LAZY
	@EntityGraph(attributePaths = "title")
	List<Watchlist> findByUser_IdOrderByAddedAtDesc(Long userId);

	// Cherche une ligne (utilisateur, titre), si le titre est dans sa watchlist
	Optional<Watchlist> findByUser_IdAndTitle_Id(Long userId, Long titleId);

	// Supprime toute la watchlist d'un utilisateur (action CLEAR)
	void deleteByUser_Id(Long userId);
}
