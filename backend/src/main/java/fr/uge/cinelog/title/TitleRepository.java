package fr.uge.cinelog.title;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.title.model.TitleType;


public interface TitleRepository extends JpaRepository<Title, Long> {
	// Titres dont le nom correspond au texte recherché, triés par nombre de votes IMDb décroissant, avec une limite de résultats	
	List<Title> findByTitleIgnoreCaseOrderByImdbVotesDesc(String title, Limit limit);

	// Titres contenant le texte, sans tenir compte de la casse, les plus connus d'abord
	List<Title> findByTitleContainingIgnoreCaseOrderByImdbVotesDesc(String text, Limit limit);

	// Titres auxquels une personne a participé, les plus connus d'abord
	List<Title> findDistinctByCredits_Person_IdOrderByImdbVotesDesc(Long personId);

	// Titre le plus connu d'une personne (pour la reconnaitre parmi ses homonymes)
	Optional<Title> findFirstByCredits_Person_IdOrderByImdbVotesDesc(Long personId);

	// Ids des titres qui respectent tous les filtres donnes (un parametre null = pas de filtre).
	@Query("""
			select t.id
			from Title t
			where (:type is null or t.type = :type)
			  and (:fromYear is null or t.releaseYear >= :fromYear)
			  and (:toYear is null or t.releaseYear <= :toYear)
			  and (:country is null or lower(t.country) like lower(concat('%', :country, '%')))
			  and (:genre is null or exists (
			        select g from Title t2 join t2.genres g where t2.id = t.id and g.name = :genre))
			""")
	List<Long> findIdsMatching(@Param("type") TitleType type, @Param("genre") String genre,
			@Param("country") String country, @Param("fromYear") Integer fromYear, @Param("toYear") Integer toYear);

	// Titres jamais complétés par TMDb, les plus connus d'abord.
	List<Title> findByTmdbFetchedAtIsNullOrderByImdbVotesDesc(Limit limit);

	// pour connaître le nombre de titres restants qui n'ont pas encore été complétés
	long countByTmdbFetchedAtIsNull();
}
