package fr.uge.cinelog.exception;

import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import fr.uge.cinelog.controller.WatchlistController;

// Traduit les exceptions de WatchlistService en codes HTTP (corps JSON ProblemDetail).
// Limité à WatchlistController pour ne pas changer le comportement des autres controllers.
@RestControllerAdvice(assignableTypes = WatchlistController.class)
public class WatchlistExceptionHandler {

	// Utilisateur, titre ou ligne de watchlist introuvable
	@ExceptionHandler(NoSuchElementException.class)
	public ProblemDetail notFound(NoSuchElementException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
	}

	// Titre déjà dans la watchlist, note d'un titre non vu
	@ExceptionHandler(IllegalStateException.class)
	public ProblemDetail conflict(IllegalStateException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
	}

	// Note hors 1..5
	@ExceptionHandler(IllegalArgumentException.class)
	public ProblemDetail badRequest(IllegalArgumentException e) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
	}
}
