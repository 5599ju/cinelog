package fr.uge.cinelog.title;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.uge.cinelog.title.model.TitleType;

class TitleDtoTest {

	private static TitleDto withGenres(List<String> genres) {
		return new TitleDto(133093L, "tt0133093", "The Matrix", TitleType.MOVIE, 1999, 136, null, 8.7, null,
				null, null, null, genres, List.of(), List.of(), List.of(), List.of());
	}

	@Test
	void shouldCopyTheListsGivenToTheConstructor() {
		var genres = new ArrayList<>(List.of("Action"));
		var dto = withGenres(genres);
		genres.add("Drama");
		assertEquals(List.of("Action"), dto.genres());
	}

	@Test
	void shouldListsBeUnmodifiable() {
		var dto = withGenres(List.of("Action"));
		assertThrows(UnsupportedOperationException.class, () -> dto.genres().add("Drama"));
	}

	@Test
	void shouldRejectNamesWithoutIds() {
		assertThrows(IllegalArgumentException.class, () -> new TitleDto(133093L, "tt0133093", "The Matrix",
				TitleType.MOVIE, 1999, 136, null, 8.7, null, null, null, null, List.of(), List.of(),
				List.of("Keanu Reeves"), List.of(), List.of()));
	}

	@Test
	void shouldRejectNullList() {
		assertThrows(NullPointerException.class, () -> withGenres(null));
	}
}
