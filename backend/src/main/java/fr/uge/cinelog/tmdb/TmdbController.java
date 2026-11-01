package fr.uge.cinelog.tmdb;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/tmdb")
public class TmdbController {
	private final TmdbService tmdb;
	private final TmdbEnrichJob job;

	// Réponse JSON de /enrich : état de la tâche, ou message d'erreur.
	public record EnrichResponse(Boolean running, Long remaining, String error) {}

	public TmdbController(TmdbService tmdb, TmdbEnrichJob job) {
		this.tmdb = tmdb;
		this.job = job;
	}

	// POST /api/tmdb/enrich : lance en tâche de fond la complétion de tous les titres pas encore interrogés.
	@PostMapping("/enrich")
	public ResponseEntity<EnrichResponse> enrich() {
		if (!tmdb.isEnabled()) {
			return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
					.body(new EnrichResponse(null, null, "tmdb.api-token absent : voir le README (secrets.properties)"));
		}
		job.start();
		return ResponseEntity.accepted().body(status());
	}

	// GET /api/tmdb/enrich : avancement de la tâche.
	@GetMapping("/enrich")
	public EnrichResponse status() {
		var status = job.status();
		return new EnrichResponse(status.running(), status.remaining(), null);
	}
}
