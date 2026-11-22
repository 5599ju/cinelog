package fr.uge.cinelog.assistant;

import static org.junit.jupiter.api.Assertions.*;

import fr.uge.cinelog.assistant.NetflixCsv.Viewing;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NetflixCsvTest {

    private static List<Viewing> read(String csv) throws IOException {
        return NetflixCsv.read(new BufferedReader(new StringReader(csv)));
    }

    @Test
    void parseEnglishExportDate() {
        assertEquals(Optional.of(new Viewing("Inception", LocalDate.of(2026, 11, 19))),
                NetflixCsv.parse("\"Inception\",\"11/19/26\""));
    }

    @Test
    void parseFrenchDateIsEmpty() {
        // seul le format de l'export anglais (mois/jour/annee sur 2 chiffres) est accepte
        assertTrue(NetflixCsv.parse("\"Inception\",\"19/11/2026\"").isEmpty());
    }

    @Test
    void parseKeepsColonsInTitle() {
        var viewing = NetflixCsv.parse("\"Breaking Bad: Saison 1 : Chute libre\",\"11/19/26\"").orElseThrow();

        assertEquals("Breaking Bad: Saison 1 : Chute libre", viewing.title());
    }

    @Test
    void parseKeepsCommasInTitle() {
        var viewing = NetflixCsv.parse("\"Love, Death & Robots: Saison 1\",\"11/2/26\"").orElseThrow();

        assertEquals("Love, Death & Robots: Saison 1", viewing.title());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "pas de virgule", "\"Inception\",\"pas une date\"", "\"\",\"11/19/26\"", "\"Inception\",\"2/31/26\""})
    void parseInvalidLineIsEmpty(String line) {
        assertTrue(NetflixCsv.parse(line).isEmpty());
    }


    @Test
    void readSkipsHeaderAndInvalidLines() throws IOException {
        var viewings = read("""
                Title,Date
                "Inception","11/19/26"
                ligne cassee
                "Dune","11/18/26"
                """);

        assertEquals(List.of(new Viewing("Inception", LocalDate.of(2026, 11, 19)),
                new Viewing("Dune", LocalDate.of(2026, 11, 18))), viewings);
    }

    @Test
    void readEmptyFile() throws IOException {
        assertTrue(read("").isEmpty());
    }

    @Test
    void readTooLongFileThrows() {
        var csv = "Title,Date\n" + "\"Dune\",\"11/18/26\"\n".repeat(20_001);

        var e = assertThrows(IllegalArgumentException.class, () -> read(csv));
        assertEquals("Fichier trop long : 20000 lignes au plus", e.getMessage());
    }

    @Test
    void viewingNullDateThrows() {
        assertThrows(NullPointerException.class, () -> new Viewing("Dune", null));
    }
}
