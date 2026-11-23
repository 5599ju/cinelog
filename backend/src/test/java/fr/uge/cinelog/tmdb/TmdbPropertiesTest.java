package fr.uge.cinelog.tmdb;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TmdbPropertiesTest {

    private static TmdbProperties withToken(String token) {
        return new TmdbProperties(token, "http://localhost", "https://image.tmdb.org/t/p/w500", "en-US");
    }

    @Test
    void configuredWithAToken() {
        assertTrue(withToken("abc").isConfigured());
    }

    @Test
    void notConfiguredWithoutToken() {
        assertAll(
                () -> assertFalse(withToken(null).isConfigured()),
                () -> assertFalse(withToken("  ").isConfigured()));
    }
}
