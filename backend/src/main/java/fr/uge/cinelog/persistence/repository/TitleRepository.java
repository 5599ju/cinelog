package fr.uge.cinelog.persistence.repository;

import fr.uge.cinelog.domain.Title;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TitleRepository extends JpaRepository<Title, Long> {

}
