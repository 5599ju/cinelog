package fr.uge.cinelog.domain;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

// Ligne de title_person : le rôle est porté par le crédit, pas par la personne
// (une même personne peut être ACTOR dans un titre et DIRECTOR dans un autre).
@Entity
@Table(name = "title_person")
public class TitleCredit {
	@EmbeddedId
	private TitleCreditId id;
	@MapsId("titleId")
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "title_id")
	private Title title;
	@MapsId("personId")
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "person_id")
	private Person person;
	// Rang du crédit selon IMDb (1 = premier crédité).
	private Integer ordering;

	public Title getTitle() { return title; }
	public Person getPerson() { return person; }
	public PersonRole getRole() { return id.getRole(); }
	public Integer getOrdering() { return ordering; }
}
