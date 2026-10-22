package fr.uge.cinelog.title.model;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

import fr.uge.cinelog.person.model.Person;
import fr.uge.cinelog.person.model.PersonRole;

@Entity
@Table(name = "title_person")
public class TitlePerson {
	@EmbeddedId
	private TitlePersonId id;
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
	public PersonRole getRole() { return id.role(); }
	public Integer getOrdering() { return ordering; }
}
