package fr.uge.cinelog.person;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.title.TitleDto;
import fr.uge.cinelog.title.TitleService;

@RestController
@RequestMapping("/api/persons")
public class PersonController {
	private final PersonService personService;
	private final TitleService titleService;

	public PersonController(PersonService personService, TitleService titleService) {
		this.personService = personService;
		this.titleService = titleService;
	}

	// GET /api/persons/634240
	@GetMapping("/{id}")
	public ResponseEntity<PersonDto> byId(@PathVariable long id) {
		return ResponseEntity.of(personService.findById(id));
	}

	// GET /api/persons?name=Christopher Nolan
	@GetMapping
	public List<PersonDto> byName(@RequestParam String name) {
		return personService.findByName(name);
	}

	// GET /api/persons/634240/titles
	@GetMapping("/{id}/titles")
	public List<TitleDto> titles(@PathVariable long id) {
		return titleService.findByPerson(id);
	}
}
