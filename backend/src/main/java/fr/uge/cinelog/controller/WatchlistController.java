package fr.uge.cinelog.controller;

import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.dto.WatchlistEntryDto;
import fr.uge.cinelog.model.WatchlistStatus;
import fr.uge.cinelog.service.WatchlistService;

// userId dans l'URL en attendant l'identification de l'utilisateur courant.
// Codes d'erreur : voir WatchlistExceptionHandler.
@RestController
@RequestMapping("/api/users/{userId}/watchlist")
public class WatchlistController {
	private final WatchlistService watchlistService;

	// Corps JSON des requêtes. Champ manquant -> 400 à la lecture du JSON.
	public record AddRequest(Long titleId, WatchlistStatus status) {
		public AddRequest {
			Objects.requireNonNull(titleId);
			Objects.requireNonNull(status);
		}
	}

	public record StatusRequest(WatchlistStatus status) {
		public StatusRequest {
			Objects.requireNonNull(status);
		}
	}

	public record RatingRequest(Integer rating) {
		public RatingRequest {
			Objects.requireNonNull(rating);
		}
	}

	public WatchlistController(WatchlistService watchlistService) {
		this.watchlistService = watchlistService;
	}

	// GET /api/users/1/watchlist
	@GetMapping
	public List<WatchlistEntryDto> list(@PathVariable long userId) {
		return watchlistService.list(userId);
	}

	// POST /api/users/1/watchlist  {"titleId": 133093, "status": "TO_WATCH"}
	@PostMapping
	public ResponseEntity<WatchlistEntryDto> add(@PathVariable long userId, @RequestBody AddRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(watchlistService.add(userId, request.titleId(), request.status()));
	}

	// PATCH /api/users/1/watchlist/133093/status  {"status": "WATCHED"}
	@PatchMapping("/{titleId}/status")
	public WatchlistEntryDto changeStatus(@PathVariable long userId, @PathVariable long titleId,
			@RequestBody StatusRequest request) {
		return watchlistService.changeStatus(userId, titleId, request.status());
	}

	// PUT /api/users/1/watchlist/133093/rating  {"rating": 4}
	@PutMapping("/{titleId}/rating")
	public WatchlistEntryDto rate(@PathVariable long userId, @PathVariable long titleId,
			@RequestBody RatingRequest request) {
		return watchlistService.rate(userId, titleId, request.rating());
	}

	// DELETE /api/users/1/watchlist/133093
	@DeleteMapping("/{titleId}")
	public ResponseEntity<Void> remove(@PathVariable long userId, @PathVariable long titleId) {
		watchlistService.remove(userId, titleId);
		return ResponseEntity.noContent().build();
	}
}
