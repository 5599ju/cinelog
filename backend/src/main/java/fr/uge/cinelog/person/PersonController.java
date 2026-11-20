package fr.uge.cinelog.person;

import java.util.List;
import java.util.Objects;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.title.TitleService;
import fr.uge.cinelog.title.TitleSummaryDto;

@RestController
@RequestMapping("/api/persons")
public class PersonController {
	private final PersonService personService;
	private final TitleService titleService;

	public PersonController(PersonService personService, TitleService titleService) {
		this.personService = Objects.requireNonNull(personService);
		this.titleService = Objects.requireNonNull(titleService);
	}

	// GET /api/persons/634240
	@GetMapping("/{id}")
	public ResponseEntity<PersonDto> byId(@PathVariable long id) {
		return ResponseEntity.of(personService.findById(id));
	}

	// GET /api/persons?name=christopher+nolan
	@GetMapping
	public List<PersonDto> byName(@RequestParam String name) {
		return personService.findByName(name);
	}

	// GET /api/persons/634240/titles : titres de la personne avec son rôle dans chacun, les plus votés d'abord
	@GetMapping("/{id}/titles")
	public List<TitleSummaryDto> titles(@PathVariable long id) {
		return titleService.titlesOf(id);
	}
}
