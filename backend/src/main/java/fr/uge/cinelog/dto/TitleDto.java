package fr.uge.cinelog.dto;

import java.util.Comparator;
import java.util.List;

import fr.uge.cinelog.model.Genre;
import fr.uge.cinelog.model.PersonRole;
import fr.uge.cinelog.model.Title;
import fr.uge.cinelog.model.TitleCredit;
import fr.uge.cinelog.model.TitleType;

// Ce qui est renvoyé en JSON : on n'expose pas l'entité directement (collections lazy).
public record TitleDto(Long id, String imdbId, String title, TitleType type, Integer releaseYear,
		Integer duration, Double imdbRating, String synopsis, String posterUrl, String country,
		List<String> genres, List<String> directors, List<String> actors) {

	public static TitleDto from(Title t) {
		return new TitleDto(t.getId(), t.getImdbId(), t.getTitle(), t.getType(), t.getReleaseYear(),
				t.getDuration(), t.getImdbRating(), t.getSynopsis(), t.getPosterUrl(), t.getCountry(),
				t.getGenres().stream().map(Genre::getName).sorted().toList(),
				names(t, PersonRole.DIRECTOR),
				names(t, PersonRole.ACTOR));
	}

	// Dans l'ordre du générique IMDb (premier crédité en tête).
	private static List<String> names(Title t, PersonRole role) {
		return t.getCredits().stream()
				.filter(c -> c.getRole() == role)
				.sorted(Comparator.comparing(TitleCredit::getOrdering, Comparator.nullsLast(Comparator.naturalOrder())))
				.map(c -> c.getPerson().getName())
				.toList();
	}
}
