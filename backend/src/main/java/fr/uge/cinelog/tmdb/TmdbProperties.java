package fr.uge.cinelog.tmdb;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Réglages "tmdb.*" de application.properties (le jeton vient de secrets.properties).
// apiToken     : "API Read Access Token" du compte TMDb (envoyé en Authorization: Bearer).
// baseUrl      : racine de l'API v3.
// imageBaseUrl : préfixe des images, suivi de poster_path / profile_path.
// language     : langue des synopsis (repli sur l'anglais si absent).
// enrichOnRead : compléter un titre depuis TMDb la première fois qu'il est consulté.
@ConfigurationProperties("tmdb")
public record TmdbProperties(String apiToken, String baseUrl, String imageBaseUrl, String language,
		boolean enrichOnRead) {

	public boolean isConfigured() {
		return apiToken != null && !apiToken.isBlank();
	}
}
