package fr.uge.cinelog.exception;

import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import fr.uge.cinelog.controller.WatchlistController;
import fr.uge.cinelog.exception.GlobalExceptionHandler.ErrorResponse;

// Traduit les exceptions de WatchlistService en codes HTTP
@RestControllerAdvice(assignableTypes = WatchlistController.class)
public class WatchlistExceptionHandler {

	// Utilisateur, titre ou ligne de watchlist introuvable
	@ExceptionHandler(NoSuchElementException.class)
	ResponseEntity<ErrorResponse> notFound(NoSuchElementException e) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND)
				.body(new ErrorResponse(e.getMessage()));
	}

	// Titre déjà dans la watchlist, note ou date de visionnage d'un titre non vu
	@ExceptionHandler(IllegalStateException.class)
	ResponseEntity<ErrorResponse> conflict(IllegalStateException e) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(new ErrorResponse(e.getMessage()));
	}

	// Note hors 1..5, date de visionnage dans le futur
	@ExceptionHandler(IllegalArgumentException.class)
	ResponseEntity<ErrorResponse> badRequest(IllegalArgumentException e) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body(new ErrorResponse(e.getMessage()));
	}
}
