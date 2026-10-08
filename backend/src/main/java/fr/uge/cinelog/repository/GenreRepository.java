package fr.uge.cinelog.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.model.Genre;

public interface GenreRepository extends JpaRepository<Genre, Long> {

}