package fr.uge.cinelog.domain;

import java.time.LocalDate;

public class WatchlistEntry {
	private Long id;
	private AppUser user;
	private Title title;
	private WatchlistStatus status;
	private Integer personalRating;
	private LocalDate watchedAt;
	private String note;
	
}
