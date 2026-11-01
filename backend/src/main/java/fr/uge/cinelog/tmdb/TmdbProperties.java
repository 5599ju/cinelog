package fr.uge.cinelog.tmdb;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Réglages "tmdb.*" de application.properties (le jeton vient de secrets.properties).
// apiToken     : "API Read Access Token" du compte TMDb (envoyé en Authorization: Bearer).
// baseUrl      : racine de l'API v3.
// imageBaseUrl : préfixe des images, suivi de poster_path / profile_path.
// language     : langue des synopsis (en-US)
// enrichOnRead : récupérer la photo d'une personne la première fois qu'elle est consultée.
@ConfigurationProperties("tmdb")
public record TmdbProperties(String apiToken, String baseUrl, String imageBaseUrl, String language,
		boolean enrichOnRead) {

	public boolean isConfigured() {
		return apiToken != null && !apiToken.isBlank();
	}
}
