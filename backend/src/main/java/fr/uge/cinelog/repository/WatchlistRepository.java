package fr.uge.cinelog.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.model.Watchlist;
import fr.uge.cinelog.model.WatchlistId;

public interface WatchlistRepository extends JpaRepository<Watchlist, WatchlistId> {

}
