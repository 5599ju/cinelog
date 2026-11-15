package fr.uge.cinelog.title;

import java.util.List;

import fr.uge.cinelog.person.model.PersonRole;
import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.title.model.TitleType;

public record TitleDto(Long id, String imdbId, String title, TitleType type, Integer releaseYear,
		Integer duration, Integer episodeCount, Double imdbRating, String synopsis, String posterUrl, String country,
		List<String> genres, List<String> directors, List<String> actors) {

	// Copie défensive : un record a toujours ses accesseurs, les listes doivent donc être non modifiables.
	public TitleDto {
		genres = List.copyOf(genres);
		directors = List.copyOf(directors);
		actors = List.copyOf(actors);
	}

	public static TitleDto from(Title t) {
		return new TitleDto(t.getId(), t.getImdbId(), t.getTitle(), t.getType(), t.getReleaseYear(),
				t.getDuration(), t.getEpisodeCount(), t.getImdbRating(), t.getSynopsis(), t.getPosterUrl(), t.getCountry(),
				t.genreNames(), t.creditNames(PersonRole.DIRECTOR), t.creditNames(PersonRole.ACTOR));
	}
}
