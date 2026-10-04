package fr.uge.cinelog.web;

import java.util.List;

import fr.uge.cinelog.domain.Genre;
import fr.uge.cinelog.domain.Person;
import fr.uge.cinelog.domain.PersonRole;
import fr.uge.cinelog.domain.Title;
import fr.uge.cinelog.domain.TitleType;

// Ce qui est renvoyé en JSON : on n'expose pas l'entité directement (collections lazy).
public record TitleDto(Long id, String title, TitleType type, Integer releaseYear, Integer duration,
		Double imdbRating, List<String> genres, List<String> directors, List<String> actors) {

	public static TitleDto from(Title t) {
		return new TitleDto(t.getId(), t.getTitle(), t.getType(), t.getReleaseYear(), t.getDuration(),
				t.getImdbRating(),
				t.getGenres().stream().map(Genre::getName).sorted().toList(),
				names(t, PersonRole.DIRECTOR),
				names(t, PersonRole.ACTOR));
	}

	private static List<String> names(Title t, PersonRole role) {
		return t.getPersons().stream().filter(p -> p.getRole() == role).map(Person::getName).sorted().toList();
	}
}
