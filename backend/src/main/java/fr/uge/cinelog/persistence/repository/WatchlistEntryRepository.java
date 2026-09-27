package fr.uge.cinelog.persistence.repository;

import fr.uge.cinelog.domain.WatchlistEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WatchlistEntryRepository extends JpaRepository<WatchlistEntry, Long> {

}