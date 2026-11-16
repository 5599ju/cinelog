package fr.uge.cinelog.embedding;

import java.util.List;
import java.util.Objects;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.embedding.EmbeddingService.SemanticMatch;

@RestController
@RequestMapping("/api/embeddings")
public class EmbeddingController {
	private final EmbeddingService service;

	public EmbeddingController(EmbeddingService service) {
		this.service = Objects.requireNonNull(service);
	}

	// GET /api/embeddings/search?q=a+hacker+discovers+reality+is+a+simulation&max=10
	@GetMapping("/search")
	public List<SemanticMatch> search(@RequestParam String q, @RequestParam(defaultValue = "10") int max) {
		return service.search(q, max);
	}
}
