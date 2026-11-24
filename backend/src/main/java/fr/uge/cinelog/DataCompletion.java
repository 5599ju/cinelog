package fr.uge.cinelog;

import java.time.Duration;
import java.util.Objects;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import fr.uge.cinelog.embedding.EmbeddingJob;
import fr.uge.cinelog.tmdb.TmdbEnrichJob;
import jakarta.annotation.PreDestroy;

// Complète la base au démarrage en tâche de fond
// TMDb (synopsis des séries), puis les embeddings
@Component
@ConditionalOnProperty(name = "cinelog.startup.complete-data", havingValue = "true", matchIfMissing = true)
public final class DataCompletion {
	private final TmdbEnrichJob tmdbJob;
	private final EmbeddingJob embeddingJob;
	private Thread thread;

	public DataCompletion(TmdbEnrichJob tmdbJob, EmbeddingJob embeddingJob) {
		this.tmdbJob = Objects.requireNonNull(tmdbJob);
		this.embeddingJob = Objects.requireNonNull(embeddingJob);
	}

	@EventListener(ApplicationReadyEvent.class)
	void start() {
		thread = Thread.ofPlatform().name("data-completion").daemon().start(() -> {
			try {
				tmdbJob.run();
				embeddingJob.run();
			} catch (InterruptedException e) {
				return;
			}
		});
	}

	@PreDestroy
	void stop() throws InterruptedException {
		if (thread != null) {
			thread.interrupt();
			thread.join(Duration.ofSeconds(30));
		}
	}
}
