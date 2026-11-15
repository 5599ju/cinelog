package fr.uge.cinelog.embedding;

import java.util.ArrayList;
import java.util.HashSet;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import fr.uge.cinelog.embedding.model.TitleEmbedding;

// Calcule le vecteur des titres qui ont un synopsis mais pas encore de vecteur (lancé par DataCompletion).
// Un seul thread : llama.cpp utilise déjà tous les cœurs pour un calcul (4 calculs en parallèle
// ne vont que 20 % plus vite). Environ 150 à 180 ms par titre sur un processeur 8 cœurs.
// Un titre en erreur (ex. texte trop long pour le modèle) est ignoré sans bloquer les autres.
// Chaque lot est enregistré dès qu'il est calculé : une relance reprend là où on s'était arrêté,
// et les séries complétées plus tard par TMDb seront prises à la relance suivante.
@Component
public class EmbeddingJob {
	private static final int BATCH = 100;

	private final EmbeddingService service;
	private final TitleEmbeddingRepository repository;
	private final EmbeddingIndex index;

	public EmbeddingJob(EmbeddingService service, TitleEmbeddingRepository repository, EmbeddingIndex index) {
		this.service = service;
		this.repository = repository;
		this.index = index;
	}

	// Calcule tous les vecteurs manquants. Bloquant : appelé par DataCompletion dans son propre thread.
	public void run() {
		IO.println("Embeddings : " + repository.countTitlesWithoutEmbedding() + " titres à calculer");
		var done = 0;
		var start = System.nanoTime();
		// Titres impossibles à vectoriser : ils restent sans vecteur et sont ignorés jusqu'à la fin de la tâche.
		var skipped = new HashSet<Long>();
		try {
			while (true) {
				// Les titres ignorés reviennent en tête de la requête : on en demande d'autant plus.
				var ids = repository.findTitleIdsWithoutEmbedding(Limit.of(BATCH + skipped.size()))
						.stream().filter(id -> !skipped.contains(id)).toList();
				if (ids.isEmpty()) {
					break;
				}
				// Calcul hors transaction : un lot prend une quinzaine de secondes.
				var embeddings = new ArrayList<TitleEmbedding>();
				for (var document : service.documents(ids)) {
					try {
						embeddings.add(new TitleEmbedding(document.titleId(), service.vector(document.text())));
					} catch (RuntimeException e) {
						// Ex. texte trop long pour le modèle : on passe au titre suivant.
						skipped.add(document.titleId());
						IO.println("Embeddings : titre " + document.titleId() + " ignore (" + e.getMessage() + ")");
					}
				}
				repository.saveAll(embeddings);
				embeddings.forEach(e -> index.put(e.getTitleId(), e.getVector()));
				done += embeddings.size();
				IO.println("Embeddings : " + done + " titres calcules ("
						+ (System.nanoTime() - start) / 1_000_000 / Math.max(done, 1) + " ms/titre, "
						+ skipped.size() + " ignores)");
			}
			IO.println("Embeddings : termine, " + done + " titres calcules, " + skipped.size() + " ignores");
		} catch (RuntimeException e) {
			// Erreur qui ne vient pas d'un titre (base, index...) : on s'arrête.
			IO.println("Embeddings : arret apres " + done + " titres (" + e.getMessage()
					+ "), relancer l'application pour reprendre");
		}
	}
}
