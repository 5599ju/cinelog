package fr.uge.cinelog.tmdb;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import fr.uge.cinelog.person.model.Person;
import fr.uge.cinelog.title.TitleRepository;
import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.title.model.TitleType;
import fr.uge.cinelog.tmdb.TmdbResponses.Country;
import fr.uge.cinelog.tmdb.TmdbResponses.Details;
import fr.uge.cinelog.tmdb.TmdbResponses.Result;

// Complète la base avec les données absentes des fichiers IMDb
@Service
public class TmdbService {
	private static final int SYNOPSIS_MAX = 4000;
	private static final int COUNTRY_MAX = 500;

	private final TmdbClient client;
	private final TmdbProperties properties;
	private final TitleRepository titleRepository;

	public TmdbService(TmdbClient client, TmdbProperties properties, TitleRepository titleRepository) {
		this.client = client;
		this.properties = properties;
		this.titleRepository = titleRepository;
	}

	public boolean isEnabled() {
		return properties.isConfigured();
	}

	// Interroge TMDb pour ce titre s'il ne l'a jamais été (appelé par TmdbEnrichJob).
	// Les erreurs HTTP remontent à l'appelant, sauf un titre inconnu de TMDb :
	// il est enregistré sans données pour ne pas être redemandé.
	@Transactional
	public void enrich(long titleId) {
		var title = titleRepository.findById(titleId).orElseThrow();
		if (title.getTmdbFetchedAt() != null) {
			return;
		}
		try {
			apply(title);
		} catch (HttpClientErrorException.NotFound _) {
			title.applyTmdb(null, null, null);
		}
	}

	private void apply(Title title) {
		var found = client.findByImdbId(title.getImdbId());
		var results = title.getType() == TitleType.MOVIE ? found.movieResults() : found.tvResults();
		if (results == null || results.isEmpty()) {
			title.applyTmdb(null, null, null);
			return;
		}
		var details = details(title.getType(), results.getFirst());
		title.applyTmdb(
				truncate(blankToNull(details.overview()), SYNOPSIS_MAX),
				client.imageUrl(details.posterPath()).orElse(null),
				truncate(countries(details.productionCountries()), COUNTRY_MAX));
	}

	private Details details(TitleType type, Result result) {
		return type == TitleType.MOVIE
				? client.movieDetails(result.id(), properties.language())
				: client.tvDetails(result.id(), properties.language());
	}

	// Seules les photos des personnes sont encore récupérées à la volée.
	public void enrichIfNeeded(Person person) {
		if (!isEnabled() || person.getPhotoUrl() != null) {
			return;
		}
		try {
			var people = client.findByImdbId(person.getImdbId()).personResults();
			if (people != null && !people.isEmpty()) {
				client.imageUrl(people.getFirst().profilePath()).ifPresent(person::setPhotoUrl);
			}
		} catch (RestClientException _) {
			IO.println("TMDb indisponible");
		}
	}

	private static String countries(List<Country> countries) {
		return countries == null || countries.isEmpty() ? null
				: String.join(", ", countries.stream().map(Country::name).toList());
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s;
	}

	private static String truncate(String s, int max) {
		return s == null || s.length() <= max ? s : s.substring(0, max);
	}
}
