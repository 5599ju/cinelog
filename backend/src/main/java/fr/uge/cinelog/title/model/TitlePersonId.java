package fr.uge.cinelog.title.model;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import fr.uge.cinelog.person.model.PersonRole;

// Clé de title_person : (title_id, person_id, role)
@Embeddable
public record TitlePersonId(
	Long titleId, 
	Long personId, 	
	@Enumerated(EnumType.STRING)
	PersonRole role) {
		
	}
