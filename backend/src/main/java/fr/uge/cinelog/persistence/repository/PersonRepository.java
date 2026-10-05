package fr.uge.cinelog.persistence.repository;

import java.util.List;

import fr.uge.cinelog.domain.Person;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonRepository extends JpaRepository<Person, Long> {
	List<Person> findByNameIgnoreCase(String name);
}
