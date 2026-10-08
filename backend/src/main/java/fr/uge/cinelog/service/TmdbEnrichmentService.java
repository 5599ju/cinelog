package fr.uge.cinelog.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;

import fr.uge.cinelog.domain.Person;
import fr.uge.cinelog.domain.Title;
import fr.uge.cinelog.domain.TitleType;
import fr.uge.cinelog.persistence.repository.TitleRepository;
import fr.uge.cinelog.tmdb.TmdbClient;
import fr.uge.cinelog.tmdb.TmdbProperties;
import fr.uge.cinelog.tmdb.TmdbResponses.Details;
import fr.uge.cinelog.tmdb.TmdbResponses.Result;

// Complète la base avec les données absentes des fichiers IMDb :
// synopsis, affiche et pays d'un titre, photo d'une personne.
@Service
public class TmdbEnrichmentService {
	private static final Logger LOGGER = LoggerFactory.getLogger(TmdbEnrichmentService.class);
	private static final String FALLBACK_LANGUAGE = "en-US";
	// Tailles des colonnes dans scripts/import-imdb.sql.
	private static final int SYNOPSIS_MAX = 4000;
	private static final int COUNTRY_MAX = 100;

	private final TmdbClient client;
	private final TmdbProperties properties;
	private final TitleRepository titleRepository;

	public TmdbEnrichmentService(TmdbClient client, TmdbProperties properties, TitleRepository titleRepository) {
		this.client = client;
		this.properties = properties;
		this.titleRepository = titleRepository;
	}

	public boolean isEnabled() {
		return properties.isConfigured();
	}

	// Interroge TMDb si ce titre ne l'a jamais été. À appeler dans une transaction :
	// la modification de l'entité est enregistrée à la fin de celle-ci.
	public void enrichIfNeeded(Title title) {
		if (!isEnabled() || title.getTmdbFetchedAt() != null) {
			return;
		}
		try {
			enrich(title);
		} catch (RestClientException e) {
			// Pas de tmdbFetchedAt : on réessaiera à la prochaine consultation.
			LOGGER.warn("TMDb indisponible pour {} : {}", title.getImdbId(), e.getMessage());
		}
	}

	private void enrich(Title title) {
		var found = client.findByImdbId(title.getImdbId());
		var results = title.getType() == TitleType.MOVIE ? found.movieResults() : found.tvResults();
		if (results == null || results.isEmpty()) {
			title.applyTmdb(null, null, null, null);   // inconnu de TMDb : ne pas redemander
			return;
		}
		var result = results.getFirst();
		var details = details(title.getType(), result, properties.language());
		var overview = details.overview();
		if (overview == null || overview.isBlank()) {
			overview = details(title.getType(), result, FALLBACK_LANGUAGE).overview();
		}
		title.applyTmdb(details.id(),
				truncate(blankToNull(overview), SYNOPSIS_MAX),
				client.imageUrl(details.posterPath()).orElse(null),
				truncate(countries(details.originCountry()), COUNTRY_MAX));
	}

	private Details details(TitleType type, Result result, String language) {
		return type == TitleType.MOVIE
				? client.movieDetails(result.id(), language)
				: client.tvDetails(result.id(), language);
	}

	// Photo d'une personne, si elle n'en a pas encore.
	public void enrichIfNeeded(Person person) {
		if (!isEnabled() || person.getPhotoUrl() != null) {
			return;
		}
		try {
			var people = client.findByImdbId(person.getImdbId()).personResults();
			if (people != null && !people.isEmpty()) {
				client.imageUrl(people.getFirst().profilePath()).ifPresent(person::setPhotoUrl);
			}
		} catch (RestClientException e) {
			LOGGER.warn("TMDb indisponible pour {} : {}", person.getImdbId(), e.getMessage());
		}
	}

	// Complète les titres jamais interrogés, les plus votés d'abord. Renvoie le nombre traité.
	@Transactional
	public int enrichBatch(int count) {
		if (!isEnabled()) {
			return 0;
		}
		List<Title> titles = titleRepository.findByTmdbFetchedAtIsNullOrderByImdbVotesDesc(Limit.of(count));
		titles.forEach(this::enrichIfNeeded);
		LOGGER.info("TMDb : {} titres traités", titles.size());
		return titles.size();
	}

	// Codes pays ISO 3166-1 ("US, GB").
	private static String countries(List<String> codes) {
		return codes == null || codes.isEmpty() ? null : String.join(", ", codes);
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s;
	}

	private static String truncate(String s, int max) {
		return s == null || s.length() <= max ? s : s.substring(0, max);
	}
}
