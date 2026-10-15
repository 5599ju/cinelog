package fr.uge.cinelog.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.service.TmdbEnrichmentService;

@RestController
@RequestMapping("/api/tmdb")
public class TmdbController {
	// Environ 3 appels TMDb par titre : on reste raisonnable par requête.
	private static final int MAX_BATCH = 500;

	private final TmdbEnrichmentService tmdb;

	// Réponse JSON de /enrich : nombre de titres traités, ou message d'erreur.
	public record EnrichResponse(Integer processed, String error) {}

	public TmdbController(TmdbEnrichmentService tmdb) {
		this.tmdb = tmdb;
	}

	// POST /api/tmdb/enrich?count=100 : complète les titres les plus votés pas encore interrogés.
	@PostMapping("/enrich")
	public ResponseEntity<EnrichResponse> enrich(@RequestParam(defaultValue = "100") int count) {
		if (!tmdb.isEnabled()) {
			return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
					.body(new EnrichResponse(null, "tmdb.api-token absent : voir le README (backend/secrets.properties)"));
		}
		return ResponseEntity.ok(new EnrichResponse(tmdb.enrichBatch(Math.clamp(count, 1, MAX_BATCH)), null));
	}
}
