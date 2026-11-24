package fr.uge.cinelog.embedding;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import fr.uge.cinelog.embedding.model.Embedding;

// Remplit l'index au démarrage, puis calcule le vecteur des titres qui ont un synopsis mais pas encore
// de vecteur (lancé par DataCompletion)
@Component
public final class EmbeddingJob {
	private static final Logger LOGGER = LoggerFactory.getLogger(EmbeddingJob.class);
	private static final int BATCH = 100;
	private static final int LOAD_BATCH = 10_000;

	private final EmbeddingService service;
	private final EmbeddingRepository repository;
	private final EmbeddingIndex index;

	public EmbeddingJob(EmbeddingService service, EmbeddingRepository repository, EmbeddingIndex index) {
		this.service = Objects.requireNonNull(service);
		this.repository = Objects.requireNonNull(repository);
		this.index = Objects.requireNonNull(index);
	}

	// Lecture par paquets dans l'ordre des identifiants, pour ne pas charger toute la table d'un coup
	@EventListener(ApplicationReadyEvent.class)
	void loadIndex() {
		var start = System.nanoTime();
		var lastId = 0L;
		for (var batch = repository.findByTitleIdGreaterThanOrderByTitleId(lastId, Limit.of(LOAD_BATCH));
				!batch.isEmpty();
				batch = repository.findByTitleIdGreaterThanOrderByTitleId(lastId, Limit.of(LOAD_BATCH))) {
			batch.forEach(e -> index.put(e.getTitleId(), e.getVector()));
			lastId = batch.getLast().getTitleId();
		}
		LOGGER.info("Embeddings : {} titres chargés en {} ms", index.size(), (System.nanoTime() - start) / 1_000_000);
	}

	// Calcule tous les vecteurs manquants. Bloquant : appelé par DataCompletion dans son propre thread.
	public void run() throws InterruptedException {
		LOGGER.info("Embeddings : {} titres à calculer", repository.countTitlesWithoutEmbedding());
		// Titres sans vecteur après leur lot : ignorés jusqu'à la fin de la tâche, sinon ils reviendraient sans fin
		var skipped = new HashSet<Long>();
		try {
			var done = computeAll(skipped);
			LOGGER.info("Embeddings : terminé, {} titres calculés, {} ignorés", done, skipped.size());
		} catch (RuntimeException e) {
			// Erreur qui ne vient pas d'un titre (base, index...) : on s'arrête.
			LOGGER.error("Embeddings : arrêt, relancer l'application pour reprendre", e);
		}
	}

	// Calcule les lots un par un jusqu'à ce qu'il n'y ait plus de titre sans vecteur
	private int computeAll(Set<Long> skipped) throws InterruptedException {
		var done = 0;
		var start = System.nanoTime();
		for (var ids = nextBatch(skipped); !ids.isEmpty(); ids = nextBatch(skipped)) {
			var embeddings = compute(ids);
			save(ids, embeddings, skipped);
			done += embeddings.size();
			LOGGER.info("Embeddings : {} titres calculés ({} ms/titre, {} ignorés)",
					done, (System.nanoTime() - start) / 1_000_000 / Math.max(done, 1), skipped.size());
		}
		return done;
	}

	// Prochain lot de titres sans vecteur.
	private List<Long> nextBatch(Set<Long> skipped) {
		return repository.findTitleIdsWithoutEmbedding(Limit.of(BATCH + skipped.size()))
				.stream().filter(id -> !skipped.contains(id)).toList();
	}

	// Vecteur de chaque titre du lot. 
	private List<Embedding> compute(List<Long> ids) throws InterruptedException {
		var embeddings = new ArrayList<Embedding>();
		for (var document : service.documents(ids)) {
			if (Thread.interrupted()) {
				throw new InterruptedException();
			}
			try {
				embeddings.add(new Embedding(document.titleId(), service.vector(document.text())));
			} catch (RuntimeException e) {
				LOGGER.warn("Embeddings : titre {} ignoré ({})", document.titleId(), e.getMessage());
			}
		}
		return embeddings;
	}

	// Enregistre le lot en base, l'ajoute à l'index, et retient (skipped) les titres du lot restés sans vecteur.
	private void save(List<Long> ids, List<Embedding> embeddings, Set<Long> skipped) {
		repository.saveAll(embeddings);
		embeddings.forEach(e -> index.put(e.getTitleId(), e.getVector()));
		var computed = embeddings.stream().map(Embedding::getTitleId).collect(Collectors.toSet());
		ids.stream().filter(id -> !computed.contains(id)).forEach(skipped::add);
	}
}
