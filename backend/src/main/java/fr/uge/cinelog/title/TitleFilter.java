package fr.uge.cinelog.title;

import com.fasterxml.jackson.annotation.JsonIgnore;
import fr.uge.cinelog.title.model.TitleType;


public record TitleFilter(TitleType titleType, String genre, String country, Integer fromYear, Integer toYear) {
    // Aucun filtre : utilise quand l'action est envoyee sans filtre (ex. depuis Swagger).
    public static final TitleFilter NONE = new TitleFilter(null, null, null, null, null);

    public TitleFilter {
        genre = blankToNull(genre);
        country = blankToNull(country);
        if (fromYear != null && toYear != null && fromYear > toYear) {
            throw new IllegalArgumentException("fromYear (" + fromYear + ") est apres toYear (" + toYear + ")");
        }
    }

    // vrai si aucun critere n'est donne : on cherche alors dans tout le catalogue.
    // JsonIgnore : sinon Jackson voit isEmpty comme un getter et ajoute "empty" dans le JSON.
    @JsonIgnore
    public boolean isEmpty() {
        return equals(NONE);
    }

    // Meme filtre sans le type (film / serie) : "une serie romantique" garde les films romantiques
    public TitleFilter withoutType() {
        return new TitleFilter(null, genre, country, fromYear, toYear);
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
