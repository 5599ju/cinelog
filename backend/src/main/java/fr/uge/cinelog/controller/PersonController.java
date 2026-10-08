package fr.uge.cinelog.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.dto.PersonDto;
import fr.uge.cinelog.dto.TitleDto;
import fr.uge.cinelog.service.CatalogService;

@RestController
@RequestMapping("/api/persons")
public class PersonController {
	private final CatalogService catalogService;

	public PersonController(CatalogService catalogService) {
		this.catalogService = catalogService;
	}

	// GET /api/persons/634240
	@GetMapping("/{id}")
	public ResponseEntity<PersonDto> byId(@PathVariable long id) {
		return ResponseEntity.of(catalogService.findPersonById(id));
	}

	// GET /api/persons?name=Christopher Nolan
	@GetMapping
	public List<PersonDto> byName(@RequestParam String name) {
		return catalogService.findPersonsByName(name);
	}

	// GET /api/persons/634240/titles
	@GetMapping("/{id}/titles")
	public List<TitleDto> titles(@PathVariable long id) {
		return catalogService.findTitlesOfPerson(id);
	}
}
