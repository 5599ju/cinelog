package fr.uge.cinelog.domain;

import java.util.Objects;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

// Clé de title_person : (title_id, person_id, role).
@Embeddable
public class TitleCreditId {
	private Long titleId;
	private Long personId;
	@Enumerated(EnumType.STRING)
	private PersonRole role;

	public PersonRole getRole() { return role; }

	@Override
	public boolean equals(Object o) {
		return o instanceof TitleCreditId other
				&& Objects.equals(titleId, other.titleId)
				&& Objects.equals(personId, other.personId)
				&& role == other.role;
	}

	@Override
	public int hashCode() {
		return Objects.hash(titleId, personId, role);
	}
}
