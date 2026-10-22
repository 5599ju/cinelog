package fr.uge.cinelog.title;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.uge.cinelog.tmdb.TmdbProperties;
import fr.uge.cinelog.tmdb.TmdbService;

// Transactional(readOnly = true): transaction en lecture seule pour éviter le dirty checking
@Service
@Transactional(readOnly = true)
public class TitleService {
	private final TitleRepository titleRepository;
	private final TmdbService tmdb;
	private final boolean enrichOnRead;

	public TitleService(TitleRepository titleRepository, TmdbService tmdb, TmdbProperties tmdbProperties) {
		this.titleRepository = titleRepository;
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

	public List<TitleDto> findByPerson(long personId) {
		return titleRepository.findDistinctByCredits_Person_Id(personId).stream().map(TitleDto::from).toList();
	}
}
