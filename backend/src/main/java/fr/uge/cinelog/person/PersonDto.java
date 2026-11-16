package fr.uge.cinelog.person;

import fr.uge.cinelog.person.model.Person;

public record PersonDto(Long id, String imdbId, String name) {

	public static PersonDto from(Person p) {
		return new PersonDto(p.getId(), p.getImdbId(), p.getName());
	}
}
