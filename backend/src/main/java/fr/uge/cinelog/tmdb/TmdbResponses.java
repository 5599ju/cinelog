package fr.uge.cinelog.tmdb;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

// Réponses JSON de TMDb, réduites aux champs utilisés.
// Doc : https://developer.themoviedb.org/reference
public final class TmdbResponses {
	private TmdbResponses() {}

	// JsonIgnoreProperties: les propriétés qui ne correspondent pas aux champs du record sont ignorées
	// -> pour réduire les champs inutiles et éviter les erreurs de désérialisation
	// @JsonProperty: faire correspondre les noms des champs JSON avec Java (camelCase)

	// GET /3/find/{imdb_id}?external_source=imdb_id
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record FindResult(
			@JsonProperty("movie_results") List<Result> movieResults,
			@JsonProperty("tv_results") List<Result> tvResults,
			@JsonProperty("person_results") List<PersonResult> personResults) {
		// Champ absent du JSON -> null : on le remplace par une liste vide, et on copie les autres.
		public FindResult {
			movieResults = copyOrEmpty(movieResults);
			tvResults = copyOrEmpty(tvResults);
			personResults = copyOrEmpty(personResults);
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Result(long id) {}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record PersonResult(long id, @JsonProperty("profile_path") String profilePath) {}

	// GET /3/movie/{id} et GET /3/tv/{id} : mêmes noms pour les champs utilisés.
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Details(
			long id,
			String overview,
			@JsonProperty("poster_path") String posterPath,
			@JsonProperty("production_countries") List<Country> productionCountries) {
		public Details {
			productionCountries = copyOrEmpty(productionCountries);
		}
	}

	private static <T> List<T> copyOrEmpty(List<T> list) {
		return list == null ? List.of() : List.copyOf(list);
	}

	// Nom anglais du pays, quelle que soit la langue demandée (même format que le CSV TMDb).
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Country(String name) {}
}
