package fr.uge.cinelog.tmdb;

import java.util.Objects;
import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import fr.uge.cinelog.tmdb.TmdbResponses.Details;
import fr.uge.cinelog.tmdb.TmdbResponses.FindResult;

// Appels HTTP à l'API TMDb v3.
@Component
public final class TmdbClient {
	private final TmdbProperties properties;
	private final RestClient restClient;

	public TmdbClient(TmdbProperties properties) {
		this.properties = Objects.requireNonNull(properties);
		this.restClient = RestClient.builder()
				.baseUrl(properties.baseUrl())
				.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiToken())
				.build();
	}

	// Retrouve un titre TMDb à partir de son identifiant IMDb (tt...).
	public FindResult findByImdbId(String imdbId) {
		return restClient.get()
				.uri("/find/{id}?external_source=imdb_id", imdbId)
				.retrieve()
				.body(FindResult.class);
	}

	public Details movieDetails(long tmdbId, String language) {
		return details("/movie/{id}?language={lang}", tmdbId, language);
	}

	public Details tvDetails(long tmdbId, String language) {
		return details("/tv/{id}?language={lang}", tmdbId, language);
	}

	private Details details(String uri, long tmdbId, String language) {
		return restClient.get().uri(uri, tmdbId, language).retrieve().body(Details.class);
	}

	// poster_path ("/abc.jpg") -> URL complète, ou vide si TMDb n'a pas d'image.
	public Optional<String> imageUrl(String path) {
		return Optional.ofNullable(path).filter(p -> !p.isBlank()).map(p -> properties.imageBaseUrl() + p);
	}
}
