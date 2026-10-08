package fr.uge.cinelog.dto;

import fr.uge.cinelog.model.Person;

public record PersonDto(Long id, String imdbId, String name, String photoUrl) {

	public static PersonDto from(Person p) {
		return new PersonDto(p.getId(), p.getImdbId(), p.getName(), p.getPhotoUrl());
	}
}
