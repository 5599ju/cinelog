package fr.uge.cinelog.tmdb;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.data.domain.Limit;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import fr.uge.cinelog.title.TitleRepository;
import fr.uge.cinelog.title.model.Title;

// Complète dans la base tous les titres jamais interrogés sur TMDb (séries et films absents du CSV).
// Un seul thread, un titre à la fois : jamais d'appels simultanés, donc loin de la limite TMDb
// (environ 50 requêtes/s par IP). Une réponse 429 met la tâche en pause le temps indiqué par TMDb.
// Chaque titre est enregistré dans sa propre transaction : un arrêt ne perd rien et une relance
// reprend là où la tâche s'était arrêtée (tmdb_fetched_at NULL).
@Component
public class TmdbEnrichJob {
	private static final int BATCH = 100;
	private static final Duration DEFAULT_WAIT = Duration.ofSeconds(10);

	private final TmdbService tmdb;
	private final TitleRepository titleRepository;
	private final AtomicBoolean running = new AtomicBoolean();

	// running : tâche en cours ; remaining : titres encore jamais interrogés.
	public record Status(boolean running, long remaining) {}

	public TmdbEnrichJob(TmdbService tmdb, TitleRepository titleRepository) {
		this.tmdb = tmdb;
		this.titleRepository = titleRepository;
	}

	// Lance la tâche si elle ne tourne pas déjà.
	public void start() {
		if (!running.compareAndSet(false, true)) {
			return;
		}
		Thread.ofVirtual().name("tmdb-enrich").start(() -> {
			try {
				run();
			} finally {
				running.set(false);
			}
		});
	}

	public Status status() {
		return new Status(running.get(), titleRepository.countByTmdbFetchedAtIsNull());
	}

	private void run() {
		var done = 0;
		try {
			for (var ids = nextIds(); !ids.isEmpty(); ids = nextIds()) {
				for (var id : ids) {
					enrichWithRetry(id);
				}
				done += ids.size();
				IO.println("TMDb : " + done + " titres complétés, "
						+ titleRepository.countByTmdbFetchedAtIsNull() + " restants");
			}
			IO.println("TMDb : tous les titres sont complétés");
		} catch (RestClientException e) {
			IO.println("TMDb : arrêt après " + done + " titres (" + e.getMessage()
					+ "), relancer avec POST /api/tmdb/enrich");
		} catch (InterruptedException _) {
			Thread.currentThread().interrupt();
		}
	}

	// Les plus votés d'abord.
	private List<Long> nextIds() {
		return titleRepository.findByTmdbFetchedAtIsNullOrderByImdbVotesDesc(Limit.of(BATCH))
				.stream().map(Title::getId).toList();
	}

	private void enrichWithRetry(long titleId) throws InterruptedException {
		while (true) {
			try {
				tmdb.enrich(titleId);
				return;
			} catch (HttpClientErrorException.TooManyRequests e) {
				var wait = retryAfter(e);
				IO.println("TMDb : limite atteinte, pause de " + wait.toSeconds() + " s");
				Thread.sleep(wait);
			}
		}
	}

	// En-tête Retry-After de la réponse 429, en secondes.
	private static Duration retryAfter(HttpClientErrorException e) {
		return Optional.ofNullable(e.getResponseHeaders())
				.map(headers -> headers.getFirst(HttpHeaders.RETRY_AFTER))
				.flatMap(TmdbEnrichJob::seconds)
				.orElse(DEFAULT_WAIT);
	}

	private static Optional<Duration> seconds(String value) {
		try {
			return Optional.of(Duration.ofSeconds(Long.parseLong(value.strip())));
		} catch (NumberFormatException _) {
			return Optional.empty();
		}
	}
}
