package fr.uge.cinelog.persistence.repository;

import fr.uge.cinelog.domain.Genre;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenreRepository extends JpaRepository<Genre, Long> {

}