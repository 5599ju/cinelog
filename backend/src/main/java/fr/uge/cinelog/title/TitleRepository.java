package fr.uge.cinelog.title;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.title.model.TitlePersonId;
import fr.uge.cinelog.title.model.TitleType;


public interface TitleRepository extends JpaRepository<Title, Long> {
	// Les limit titres d'une personne les plus votés d'abord (id ensuite : ordre stable entre deux appels).
	// On part de title_person (index sur person_id) puis on lit les titres par clé primaire.
	// La requête dérivée (findDistinctByCredits_Person_Id...) faisait parcourir toute la table title à H2.
	// "in" plutôt qu'un join : un titre où la personne est ACTOR et DIRECTOR n'apparaît qu'une fois.
	@Query("""
			select t
			from Title t
			where t.id in (
				select tp.title.id
				from TitlePerson tp
				where tp.person.id = :personId)
			order by t.imdbVotes desc nulls last, t.id
			""")
	List<Title> findByPerson(@Param("personId") long personId, Limit limit);

	// Crédits d'une personne (titre + rôle), lus dans l'index de title_person sans charger les titres.
	@Query("""
			select tp.id
			from TitlePerson tp
			where tp.person.id = :personId
			""")
	List<TitlePersonId> findCreditIdsByPerson(@Param("personId") long personId);

	// Titres dont le nom correspond au texte recherché, triés par nombre de votes IMDb décroissant, avec une limite de résultats	
	List<Title> findByTitleIgnoreCaseOrderByImdbVotesDesc(String title, Limit limit);

	// Titres contenant le texte, sans tenir compte de la casse, les plus connus d'abord
	List<Title> findByTitleContainingIgnoreCaseOrderByImdbVotesDesc(String text, Limit limit);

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
