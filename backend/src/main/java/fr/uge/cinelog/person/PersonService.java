package fr.uge.cinelog.person;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.domain.Limit;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Transactional(readOnly = true): transaction en lecture seule pour éviter le dirty checking
@Service
@Transactional(readOnly = true)
public class PersonService {
	private final PersonRepository personRepository;

	public PersonService(PersonRepository personRepository) {
		this.personRepository = Objects.requireNonNull(personRepository);
	}

	public Optional<PersonDto> findById(long id) {
		return personRepository.findById(id).map(PersonDto::from);
	}

	public List<PersonDto> findByName(String name) {
		Objects.requireNonNull(name);
		if (name.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nom obligatoire");
		}
		return personRepository.findByNameIgnoreCase(name.strip()).stream().map(PersonDto::from).toList();
	}

	// Les max personnes dont le nom contient text, la plus connue d'abord. QUAND : action PERSON.
	public List<PersonDto> mostKnownByNameContaining(String text, int max) {
		return personRepository.findMostKnownByNameContaining(text.strip(), Limit.of(max)).stream()
				.map(PersonDto::from)
				.toList();
	}
}
