package fr.uge.cinelog.title;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.title.model.Title;


public interface TitleRepository extends JpaRepository<Title, Long> {
	// Titres qui s'appellent exactement title, sans tenir compte de la casse.
	List<Title> findByTitleIgnoreCase(String title);

	// Titres dont le nom correspond au texte recherché, triés par nombre de votes IMDb décroissant, avec une limite de résultats	
	List<Title> findByTitleIgnoreCaseOrderByImdbVotesDesc(String title, Limit limit);

	// Titres contenant le texte, sans tenir compte de la casse, les plus connus d'abord
	List<Title> findByTitleContainingIgnoreCaseOrderByImdbVotesDesc(String text, Limit limit);

	// Titres auxquels une personne a participé
	List<Title> findDistinctByCredits_Person_Id(Long personId);

	// Titres jamais complétés par TMDb, les plus connus d'abord.
	List<Title> findByTmdbFetchedAtIsNullOrderByImdbVotesDesc(Limit limit);

	// pour connaître le nombre de titres restants qui n'ont pas encore été complétés
	long countByTmdbFetchedAtIsNull();
}
