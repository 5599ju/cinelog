package fr.uge.cinelog.tmdb;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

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
		this.client = Objects.requireNonNull(client);
		this.properties = Objects.requireNonNull(properties);
		this.titleRepository = Objects.requireNonNull(titleRepository);
	}

	public boolean isEnabled() {
		return properties.isConfigured();
	}

	// Interroge TMDb pour ce titre s'il ne l'a jamais été (appelé par TmdbEnrichJob).
	// Les erreurs HTTP remontent à l'appelant, sauf un titre inconnu de TMDb :
	// il est enregistré sans données pour ne pas être redemandé.
	public void enrich(long titleId) {
		var title = titleRepository.findById(titleId).orElseThrow();
		if (title.isTmdbFetched()) {
			return;
		}
		try {
			apply(title);
		} catch (HttpClientErrorException.NotFound _) {
			title.applyTmdb(null, null, null);
		}
		titleRepository.save(title);
	}

	private void apply(Title title) {
		var found = client.findByImdbId(title.getImdbId());
		var results = title.getType() == TitleType.MOVIE ? found.movieResults() : found.tvResults();
		if (results.isEmpty()) {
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

	private static String countries(List<Country> countries) {
		return countries.isEmpty() ? null
				: String.join(", ", countries.stream().map(Country::name).toList());
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s;
	}

	private static String truncate(String s, int max) {
		return s == null || s.length() <= max ? s : s.substring(0, max);
	}
}
