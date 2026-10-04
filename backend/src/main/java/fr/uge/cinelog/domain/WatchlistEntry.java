package fr.uge.cinelog.domain;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class WatchlistEntry {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@ManyToOne
	private AppUser user;
	@ManyToOne
	private Title title;
	@Enumerated(EnumType.STRING)
	private WatchlistStatus status;
	private Integer personalRating;
	private LocalDate watchedAt;
	private String note;

}
