package fr.uge.cinelog.embedding;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.embedding.EmbeddingService.SemanticMatch;

@RestController
@RequestMapping("/api/embeddings")
public class EmbeddingController {
	private static final int MIN_QUERY_LENGTH = 3;
	private static final int MAX_RESULTS = 50;

	private final EmbeddingService service;

	public EmbeddingController(EmbeddingService service) {
		this.service = service;
	}

	// GET /api/embeddings/search?q=a hacker discovers reality is a simulation&max=10
	@GetMapping("/search")
	public ResponseEntity<List<SemanticMatch>> search(@RequestParam String q,
			@RequestParam(defaultValue = "10") int max) {
		if (q.strip().length() < MIN_QUERY_LENGTH || max < 1) {
			return ResponseEntity.badRequest().build();
		}
		return ResponseEntity.ok(service.search(q, Math.min(max, MAX_RESULTS)));
	}
}
