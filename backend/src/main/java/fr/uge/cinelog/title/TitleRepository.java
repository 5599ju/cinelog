package fr.uge.cinelog.title;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.title.model.Title;


public interface TitleRepository extends JpaRepository<Title, Long> {
	// Titres dont le nom correspond au texte recherché, triés par nombre de votes IMDb décroissant, avec une limite de résultats	
	List<Title> findByTitleIgnoreCaseOrderByImdbVotesDesc(String title, Limit limit);

	// Titres contenant le texte, sans tenir compte de la casse, les plus connus d'abord
	List<Title> findByTitleContainingIgnoreCaseOrderByImdbVotesDesc(String text, Limit limit);

	// Titres auxquels une personne a participé, les plus connus d'abord
	List<Title> findDistinctByCredits_Person_IdOrderByImdbVotesDesc(Long personId);

	// Titre le plus connu d'une personne (pour la reconnaitre parmi ses homonymes)
	Optional<Title> findFirstByCredits_Person_IdOrderByImdbVotesDesc(Long personId);

	// Titres jamais complétés par TMDb, les plus connus d'abord.
	List<Title> findByTmdbFetchedAtIsNullOrderByImdbVotesDesc(Limit limit);

	// pour connaître le nombre de titres restants qui n'ont pas encore été complétés
	long countByTmdbFetchedAtIsNull();
}
