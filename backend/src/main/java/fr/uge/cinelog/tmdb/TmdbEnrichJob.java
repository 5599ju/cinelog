package fr.uge.cinelog.tmdb;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
public final class TmdbEnrichJob {
	private static final Logger LOGGER = LoggerFactory.getLogger(TmdbEnrichJob.class);
	private static final int BATCH = 100;
	private static final Duration DEFAULT_WAIT = Duration.ofSeconds(10);

	private final TmdbService tmdb;
	private final TitleRepository titleRepository;

	public TmdbEnrichJob(TmdbService tmdb, TitleRepository titleRepository) {
		this.tmdb = Objects.requireNonNull(tmdb);
		this.titleRepository = Objects.requireNonNull(titleRepository);
	}

	// Complète tous les titres restants. Bloquant : appelé par DataCompletion dans son propre thread.
	public void run() throws InterruptedException {
		if (!tmdb.isEnabled()) {
			LOGGER.warn("TMDb : tmdb.api-token absent, complétion ignorée");
			return;
		}
		LOGGER.info("TMDb : {} titres à compléter", titleRepository.countByTmdbFetchedAtIsNull());
		var done = 0;
		try {
			for (var ids = nextIds(); !ids.isEmpty(); ids = nextIds()) {
				for (var id : ids) {
					if (Thread.interrupted()) {
						throw new InterruptedException();
					}
					enrichWithRetry(id);
				}
				done += ids.size();
				LOGGER.info("TMDb : {} titres complétés, {} restants", done, titleRepository.countByTmdbFetchedAtIsNull());
			}
			LOGGER.info("TMDb : tous les titres sont complétés");
		} catch (RestClientException e) {
			LOGGER.error("TMDb : arrêt après {} titres ({}), relancer l'application pour reprendre", done, e.getMessage());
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
				LOGGER.warn("TMDb : limite atteinte, pause de {} s", wait.toSeconds());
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
