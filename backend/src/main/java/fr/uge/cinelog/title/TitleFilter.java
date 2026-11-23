package fr.uge.cinelog.title;

import com.fasterxml.jackson.annotation.JsonIgnore;
import fr.uge.cinelog.title.model.TitleType;


public record TitleFilter(TitleType titleType, String genre, String country, Integer fromYear, Integer toYear, boolean lesserKnown) {
    public static final long LESSER_KNOWN_MAX_VOTES = 20_000;
    // Aucun filtre : utilise quand l'action est envoyee sans filtre (ex. depuis Swagger).
    public static final TitleFilter NONE = new TitleFilter(null, null, null, null, null, false);

    public TitleFilter {
        genre = blankToNull(genre);
        country = blankToNull(country);
        if (fromYear != null && toYear != null && fromYear > toYear) {
            throw new IllegalArgumentException("fromYear (" + fromYear + ") est apres toYear (" + toYear + ")");
        }
    }

    public TitleFilter(TitleType titleType, String genre, String country, Integer fromYear, Integer toYear) {
        this(titleType, genre, country, fromYear, toYear, false);
    }

    // vrai si aucun critere n'est donne : on cherche alors dans tout le catalogue.
    // JsonIgnore : sinon Jackson voit isEmpty comme un getter et ajoute "empty" dans le JSON.
    @JsonIgnore
    public boolean isEmpty() {
        return equals(NONE);
    }

    public TitleFilter forLikedTitles() {
        return new TitleFilter(null, genre, country, fromYear, toYear, false);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
