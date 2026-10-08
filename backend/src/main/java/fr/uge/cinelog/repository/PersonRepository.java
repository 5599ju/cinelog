package fr.uge.cinelog.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.uge.cinelog.model.Person;

public interface PersonRepository extends JpaRepository<Person, Long> {
	List<Person> findByNameIgnoreCase(String name);
}
