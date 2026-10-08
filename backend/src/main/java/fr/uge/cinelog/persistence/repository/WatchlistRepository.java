package fr.uge.cinelog.persistence.repository;

import fr.uge.cinelog.domain.Watchlist;
import fr.uge.cinelog.domain.WatchlistId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WatchlistRepository extends JpaRepository<Watchlist, WatchlistId> {

}
