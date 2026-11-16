package fr.uge.cinelog.person;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.person.model.Person;

public interface PersonRepository extends JpaRepository<Person, Long> {
	// Personnes qui s'appellent exactement name, sans tenir compte de la casse
	List<Person> findByNameIgnoreCase(String name);
}
