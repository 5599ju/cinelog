package fr.uge.cinelog.title;

import java.util.Comparator;
import java.util.List;

import fr.uge.cinelog.person.model.PersonRole;
import fr.uge.cinelog.title.model.Genre;
import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.title.model.TitlePerson;
import fr.uge.cinelog.title.model.TitleType;

public record TitleDto(Long id, String imdbId, String title, TitleType type, Integer releaseYear,
		Integer duration, Integer episodeCount, Double imdbRating, String synopsis, String posterUrl, String country,
		List<String> genres, List<String> directors, List<String> actors) {

	public static TitleDto from(Title t) {
		return new TitleDto(t.getId(), t.getImdbId(), t.getTitle(), t.getType(), t.getReleaseYear(),
				t.getDuration(), t.getEpisodeCount(), t.getImdbRating(), t.getSynopsis(), t.getPosterUrl(), t.getCountry(),
				t.getGenres().stream().map(Genre::getName).sorted().toList(),
				names(t, PersonRole.DIRECTOR),
				names(t, PersonRole.ACTOR));
	}

	// Dans l'ordre du générique IMDb (premier crédité en tête).
	private static List<String> names(Title t, PersonRole role) {
		return t.getCredits().stream()
				.filter(c -> c.getRole() == role)
				.sorted(Comparator.comparing(TitlePerson::getOrdering, Comparator.nullsLast(Comparator.naturalOrder())))
				.map(c -> c.getPerson().getName())
				.toList();
	}
}
