package fr.uge.cinelog.person;

import java.util.List;

import org.springframework.data.domain.Limit;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.uge.cinelog.person.model.Person;

public interface PersonRepository extends JpaRepository<Person, Long> {
	// Personnes qui s'appellent exactement name, sans tenir compte de la casse
	List<Person> findByNameIgnoreCase(String name);

	// Personnes dont le nom contient text (sans tenir compte des majuscules), la plus connue d'abord.
	@Query("""
			select p
			from TitlePerson tp
			join tp.person p
			join tp.title t
			where lower(p.name) like lower(concat('%', :text, '%'))
			group by p
			order by max(t.imdbVotes) desc
			""")
	List<Person> findMostKnownByNameContaining(@Param("text") String text, Limit limit);
}
