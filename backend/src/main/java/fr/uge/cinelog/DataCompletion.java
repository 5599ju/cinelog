package fr.uge.cinelog;

import java.util.Objects;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import fr.uge.cinelog.embedding.EmbeddingJob;
import fr.uge.cinelog.tmdb.TmdbEnrichJob;

// Complète la base au démarrage en tâche de fond
// TMDb (synopsis des séries), puis les embeddings
@Component
@ConditionalOnProperty(name = "cinelog.startup.complete-data", havingValue = "true", matchIfMissing = true)
public final class DataCompletion {
	private final TmdbEnrichJob tmdbJob;
	private final EmbeddingJob embeddingJob;

	public DataCompletion(TmdbEnrichJob tmdbJob, EmbeddingJob embeddingJob) {
		this.tmdbJob = Objects.requireNonNull(tmdbJob);
		this.embeddingJob = Objects.requireNonNull(embeddingJob);
	}

	@EventListener(ApplicationReadyEvent.class)
	public void start() {
		Thread.ofVirtual().name("data-completion").start(() -> {
			tmdbJob.run();
			embeddingJob.run();
		});
	}
}
