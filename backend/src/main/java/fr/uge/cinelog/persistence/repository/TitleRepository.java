package fr.uge.cinelog.persistence.repository;

import java.util.List;

import fr.uge.cinelog.domain.Title;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TitleRepository extends JpaRepository<Title, Long> {
	List<Title> findByTitleIgnoreCase(String title);
}
