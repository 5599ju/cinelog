package fr.uge.cinelog.persistence.repository;

import java.util.List;

import fr.uge.cinelog.domain.Title;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TitleRepository extends JpaRepository<Title, Long> {
	List<Title> findByTitleIgnoreCase(String title);

	// Titres auxquels une personne a participé (acteur ou réalisateur).
	List<Title> findDistinctByCredits_Person_Id(Long personId);

	// Titres jamais complétés par TMDb, les plus connus d'abord.
	List<Title> findByTmdbFetchedAtIsNullOrderByImdbVotesDesc(Limit limit);
}
