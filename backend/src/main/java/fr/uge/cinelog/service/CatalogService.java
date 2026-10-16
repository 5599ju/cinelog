package fr.uge.cinelog.service;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.repository.PersonRepository;
import fr.uge.cinelog.repository.TitleRepository;
import fr.uge.cinelog.tmdb.TmdbProperties;
import fr.uge.cinelog.dto.PersonDto;
import fr.uge.cinelog.dto.TitleDto;
import fr.uge.cinelog.dto.TitleSummaryDto;

// Transactional(readOnly = true): transaction en lecture seule pour éviter le dirty checking
@Service
@Transactional(readOnly = true)
public class CatalogService {
	private final TitleRepository titleRepository;
	private final PersonRepository personRepository;
	private final TmdbService tmdb;
	private final boolean enrichOnRead;

	public CatalogService(TitleRepository titleRepository, PersonRepository personRepository,
			TmdbService tmdb, TmdbProperties tmdbProperties) {
		this.titleRepository = titleRepository;
		this.personRepository = personRepository;
		this.tmdb = tmdb;
		this.enrichOnRead = tmdbProperties.enrichOnRead();
	}

	// Pas en lecture seule : complète le titre depuis TMDb à sa première consultation.
	@Transactional
	public Optional<TitleDto> findById(long id) {
		return titleRepository.findById(id).map(t -> {
			if (enrichOnRead) {
				tmdb.enrichIfNeeded(t);
			}
			return TitleDto.from(t);
		});
	}

	public List<TitleDto> findByTitle(String title) {
		return titleRepository.findByTitleIgnoreCase(title).stream().map(TitleDto::from).toList();
	}

	public List<TitleSummaryDto> search(String text, int max) {
		return titleRepository.findByTitleContainingIgnoreCaseOrderByImdbVotesDesc(text.strip(), Limit.of(max))
				.stream().map(TitleSummaryDto::from).toList();
	}

	@Transactional
	public Optional<PersonDto> findPersonById(long id) {
		return personRepository.findById(id).map(p -> {
			if (enrichOnRead) {
				tmdb.enrichIfNeeded(p);
			}
			return PersonDto.from(p);
		});
	}

	public List<PersonDto> findPersonsByName(String name) {
		return personRepository.findByNameIgnoreCase(name).stream().map(PersonDto::from).toList();
	}

	public List<TitleDto> findTitlesOfPerson(long personId) {
		return titleRepository.findDistinctByCredits_Person_Id(personId).stream().map(TitleDto::from).toList();
	}
}
