package fr.uge.cinelog.web;

import fr.uge.cinelog.domain.Person;

public record PersonDto(Long id, String imdbId, String name, String photoUrl) {

	public static PersonDto from(Person p) {
		return new PersonDto(p.getId(), p.getImdbId(), p.getName(), p.getPhotoUrl());
	}
}
