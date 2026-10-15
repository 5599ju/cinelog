package fr.uge.cinelog.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.dto.TitleDto;
import fr.uge.cinelog.dto.TitleSummaryDto;
import fr.uge.cinelog.service.CatalogService;

@RestController
@RequestMapping("/api/titles")
public class TitleController {
	private static final int MIN_SEARCH_LENGTH = 2;
	private static final int MAX_SEARCH_RESULTS = 20;

	private final CatalogService catalogService;

	public TitleController(CatalogService catalogService) {
		this.catalogService = catalogService;
	}

	// GET /api/titles/133093
	@GetMapping("/{id}")
	public ResponseEntity<TitleDto> byId(@PathVariable long id) {
		return ResponseEntity.of(catalogService.findById(id));
	}

	// GET /api/titles?title=The Matrix
	@GetMapping
	public List<TitleDto> byTitle(@RequestParam String title) {
		return catalogService.findByTitle(title);
	}

	// GET /api/titles/search?q=matrix : titres contenant le texte, 20 au plus, les plus votés d'abord
	@GetMapping("/search")
	public ResponseEntity<List<TitleSummaryDto>> search(@RequestParam String q) {
		if (q.strip().length() < MIN_SEARCH_LENGTH) {
			return ResponseEntity.badRequest().build();
		}
		return ResponseEntity.ok(catalogService.search(q, MAX_SEARCH_RESULTS));
	}
}
