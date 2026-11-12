package fr.uge.cinelog.title;

import fr.uge.cinelog.title.model.Title;
import fr.uge.cinelog.title.model.TitleType;

// Version légère de TitleDto pour les listes de résultats : sans genre et castings
public record TitleSummaryDto(Long id, String title, TitleType type, Integer releaseYear, Double imdbRating,
		Long imdbVotes, String posterUrl) {

	public static TitleSummaryDto from(Title t) {
		return new TitleSummaryDto(t.getId(), t.getTitle(), t.getType(), t.getReleaseYear(), t.getImdbRating(),
				t.getImdbVotes(), t.getPosterUrl());
	}
}
