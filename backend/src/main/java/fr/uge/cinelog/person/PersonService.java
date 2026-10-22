package fr.uge.cinelog.person;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.tmdb.TmdbProperties;
import fr.uge.cinelog.tmdb.TmdbService;

// Transactional(readOnly = true): transaction en lecture seule pour éviter le dirty checking
@Service
@Transactional(readOnly = true)
public class PersonService {
	private final PersonRepository personRepository;
	private final TmdbService tmdb;
	private final boolean enrichOnRead;

	public PersonService(PersonRepository personRepository, TmdbService tmdb, TmdbProperties tmdbProperties) {
		this.personRepository = personRepository;
		this.tmdb = tmdb;
		this.enrichOnRead = tmdbProperties.enrichOnRead();
	}

	// Pas en lecture seule : complète la photo depuis TMDb à la première consultation.
	@Transactional
	public Optional<PersonDto> findById(long id) {
		return personRepository.findById(id).map(p -> {
			if (enrichOnRead) {
				tmdb.enrichIfNeeded(p);
			}
			return PersonDto.from(p);
		});
	}

	public List<PersonDto> findByName(String name) {
		return personRepository.findByNameIgnoreCase(name).stream().map(PersonDto::from).toList();
	}
}
