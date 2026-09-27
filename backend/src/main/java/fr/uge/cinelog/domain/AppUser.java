package fr.uge.cinelog.domain;

import java.util.Set;

public class AppUser {
	private Long id;
    private String pseudo;
    private Set<WatchlistEntry> watchlist;
}
