package fr.uge.cinelog.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.dto.TitleDto;
import fr.uge.cinelog.service.CatalogService;

@RestController
@RequestMapping("/api/titles")
public class TitleController {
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
}
