package fr.uge.cinelog.tmdb;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.tmdb.TmdbResponses.Country;
import fr.uge.cinelog.tmdb.TmdbResponses.Details;
import fr.uge.cinelog.tmdb.TmdbResponses.FindResult;
import fr.uge.cinelog.tmdb.TmdbResponses.Result;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class TmdbResponsesTest {
    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void findResultReadsBothListsAndIgnoresOtherFields() {
        var found = mapper.readValue("""
                {"movie_results":[{"id":27205,"title":"Inception"}],"tv_results":[],"person_results":[]}""",
                FindResult.class);

        assertAll(
                () -> assertEquals(List.of(new Result(27205)), found.movieResults()),
                () -> assertTrue(found.tvResults().isEmpty()));
    }

    @Test
    void missingListsBecomeEmpty() {
        var found = mapper.readValue("{}", FindResult.class);
        var details = mapper.readValue("{\"id\":1}", Details.class);

        assertAll(
                () -> assertTrue(found.movieResults().isEmpty()),
                () -> assertTrue(found.tvResults().isEmpty()),
                () -> assertTrue(details.productionCountries().isEmpty()));
    }

    @Test
    void detailsMapsSnakeCaseNames() {
        var details = mapper.readValue("""
                {"id":27205,"overview":"A thief.","poster_path":"/abc.jpg","runtime":148,
                 "production_countries":[{"iso_3166_1":"GB","name":"United Kingdom"}]}""", Details.class);

        assertEquals(new Details(27205, "A thief.", "/abc.jpg", List.of(new Country("United Kingdom"))), details);
    }

    @Test
    void listsAreCopiedAndUnmodifiable() {
        var results = new ArrayList<>(List.of(new Result(1)));
        var found = new FindResult(results, null);
        results.clear();

        assertAll(
                () -> assertEquals(List.of(new Result(1)), found.movieResults()),
                () -> assertThrows(UnsupportedOperationException.class, () -> found.movieResults().clear()));
    }
}
