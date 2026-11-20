package fr.uge.cinelog.title;

import java.util.List;
import java.util.Objects;

import fr.uge.cinelog.person.model.PersonRole;

// Un titre de la fiche d'une personne, avec ce qu'elle y a fait (ACTOR, DIRECTOR ou les deux).
public record TitlePersonDto(TitleSummaryDto title, List<PersonRole> roles) {
	public TitlePersonDto {
		Objects.requireNonNull(title);
		roles = List.copyOf(roles);
		if (roles.isEmpty()) {
			throw new IllegalArgumentException("un crédit a au moins un rôle");
		}
	}
}
