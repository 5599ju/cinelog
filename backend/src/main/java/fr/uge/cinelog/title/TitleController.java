package fr.uge.cinelog.title;

import java.util.List;
import java.util.Objects;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/titles")
public class TitleController {
	private final TitleService titleService;

	public TitleController(TitleService titleService) {
		this.titleService = Objects.requireNonNull(titleService);
	}

	// GET /api/titles/133093
	@GetMapping("/{id}")
	public ResponseEntity<TitleDto> byId(@PathVariable long id) {
		return ResponseEntity.of(titleService.findById(id));
	}

	// GET /api/titles/search?q=matrix : titres contenant le texte, 20 au plus, les plus votés d'abord
	@GetMapping("/search")
	public List<TitleSummaryDto> search(@RequestParam String q) {
		return titleService.search(q);
	}
}
