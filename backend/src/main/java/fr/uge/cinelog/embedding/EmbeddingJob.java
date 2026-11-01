package fr.uge.cinelog.embedding;

import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import fr.uge.cinelog.embedding.model.TitleEmbedding;

// Calcule en tâche de fond le vecteur des titres qui ont un synopsis mais pas encore de vecteur.
// Un seul thread : llama.cpp utilise déjà tous les cœurs pour un calcul (4 calculs en parallèle
// ne vont que 20 % plus vite). Environ 150 à 180 ms par titre sur un processeur 8 cœurs.
// Chaque lot est enregistré dès qu'il est calculé : une relance reprend là où on s'était arrêté,
// et les séries complétées plus tard par TMDb seront prises à la relance suivante.
@Component
public class EmbeddingJob {
	private static final int BATCH = 100;

	private final EmbeddingService service;
	private final TitleEmbeddingRepository repository;
	private final EmbeddingIndex index;
	private final AtomicBoolean running = new AtomicBoolean();

	// running : tâche en cours ; computed : titres qui ont un vecteur ; remaining : titres à calculer.
	public record Status(boolean running, long computed, long remaining) {}

	public EmbeddingJob(EmbeddingService service, TitleEmbeddingRepository repository, EmbeddingIndex index) {
		this.service = service;
		this.repository = repository;
		this.index = index;
	}

	// Lance la tâche si elle ne tourne pas déjà, pour max titres au plus (0 : tous).
	public void start(int max) {
		if (max < 0) {
			throw new IllegalArgumentException("max doit etre >= 0");
		}
		if (!running.compareAndSet(false, true)) {
			return;
		}
		Thread.ofVirtual().name("embedding").start(() -> {
			try {
				run(max == 0 ? Integer.MAX_VALUE : max);
			} finally {
				running.set(false);
			}
		});
	}

	public Status status() {
		return new Status(running.get(), repository.count(), repository.countTitlesWithoutEmbedding());
	}

	private void run(int max) {
		var done = 0;
		var start = System.nanoTime();
		try {
			while (done < max) {
				var ids = repository.findTitleIdsWithoutEmbedding(Limit.of(Math.min(BATCH, max - done)));
				if (ids.isEmpty()) {
					break;
				}
				// Calcul hors transaction : un lot prend une quinzaine de secondes.
				var embeddings = service.documents(ids).stream()
						.map(d -> new TitleEmbedding(d.titleId(), service.vector(d.text())))
						.toList();
				repository.saveAll(embeddings);
				embeddings.forEach(e -> index.put(e.getTitleId(), e.getVector()));
				done += embeddings.size();
				IO.println("Embeddings : " + done + " titres calcules ("
						+ (System.nanoTime() - start) / 1_000_000 / done + " ms/titre)");
			}
		} catch (RuntimeException e) {
			IO.println("Embeddings : arret apres " + done + " titres (" + e.getMessage()
					+ "), relancer avec POST /api/embeddings/compute");
		}
	}
}
