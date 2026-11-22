package fr.uge.cinelog.assistant;

import java.io.BufferedReader;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;


final class NetflixCsv {
    private static final int MAX_LINES = 20_000;

    //Date Mois/jour/annee
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("M/d/uu")
            .withResolverStyle(ResolverStyle.STRICT);//refeuse le reste

    record Viewing(String title, LocalDate date) {
        Viewing {
            Objects.requireNonNull(title);
            Objects.requireNonNull(date);
        }
    }

    private NetflixCsv() {
        throw new AssertionError("Classe utilitaire : pas d'instance");
    }

    // Lit le csv et ajoute dans une liste titre date 
    static List<Viewing> read(BufferedReader reader) throws IOException {
        Objects.requireNonNull(reader);
        var viewings = new ArrayList<Viewing>();
        if (reader.readLine() == null) {
            return viewings;   // si fichier vide
        }
        var count = 0;
        while (true) {
            var line = reader.readLine();   // ligne suivante, null a la fin du fichier
            if (line == null) {
                return viewings;
            }
            count++;
            if (count > MAX_LINES) {
                throw new IllegalArgumentException("Fichier trop long : " + MAX_LINES + " lignes au plus");
            }
            parse(line).ifPresent(viewings::add); 
        }
    }

    //analyse la ligne et creer l'objet Viewing
    //"Breaking Bad: Season 1: Pilot","1/1/26"  -> Optional[Viewing("Breaking Bad: Season 1: Pilot", 2026-01-01)]
    static Optional<Viewing> parse(String line) {
        Objects.requireNonNull(line);
        var comma = line.lastIndexOf(','); //index derniere ,
        if (comma < 0) {
            return Optional.empty();
        }
        var title = unquote(line.substring(0, comma));
        return date(unquote(line.substring(comma + 1)))
                .filter(_ -> !title.isEmpty())
                .map(date -> new Viewing(title, date));
    }

    // enleve les guillemets autour d'un champ CSV
    //"Breaking Bad"-> Breaking Bad
    // strip : enleve les espaces au debut et a la fin
        // startsWith / endsWith : vrai si le texte commence / finit par ce caractere
    private static String unquote(String field) {
        var text = field.strip();   
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            text = text.substring(1, text.length() - 1); 
        }
        return text.replace("\"\"", "\"").strip();     //remplace chaque "" par "
    }

    //transforme le texte d'une date en objet LocalDate sinon optional vide
    private static Optional<LocalDate> date(String text) {
        try {
            return Optional.of(LocalDate.parse(text, DATE));
        } catch (DateTimeParseException _) {
            return Optional.empty();
        }
    }
}
