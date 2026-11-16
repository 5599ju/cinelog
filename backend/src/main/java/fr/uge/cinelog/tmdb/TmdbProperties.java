package fr.uge.cinelog.tmdb;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Réglages "tmdb.*" de application.properties (le jeton vient de secrets.properties).
// apiToken     : "API Read Access Token" du compte TMDb (envoyé en Authorization: Bearer).
// baseUrl      : racine de l'API v3.
// imageBaseUrl : préfixe des affiches, suivi de poster_path.
// language     : langue des synopsis (en-US)
@ConfigurationProperties("tmdb")
public record TmdbProperties(String apiToken, String baseUrl, String imageBaseUrl, String language) {

	public boolean isConfigured() {
		return apiToken != null && !apiToken.isBlank();
	}
}
