package fr.uge.cinelog.embedding;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Réglages "cinelog.ai.embedding.*" de application.properties.
// modelPath   : fichier GGUF d'EmbeddingGemma.
// maxParallel : nombre de calculs d'embedding en même temps (recherches pendant la tâche de fond).
// dimensions  : taille des vecteurs gardés. EmbeddingGemma en produit 768, entraînés pour qu'on puisse
//               n'en garder que les premières composantes (512, 256 ou 128) en perdant peu de qualité.
@ConfigurationProperties(prefix = "cinelog.ai.embedding")
public record EmbeddingProperties(Path modelPath, int maxParallel, int dimensions) {
	public static final int MODEL_DIMENSIONS = 768;
	private static final Set<Integer> ALLOWED_DIMENSIONS = Set.of(128, 256, 512, MODEL_DIMENSIONS);

	public EmbeddingProperties {
		Objects.requireNonNull(modelPath, "cinelog.ai.embedding.model-path manquant");
		if (maxParallel < 1) {
			throw new IllegalArgumentException("max-parallel doit etre >= 1");
		}
		if (!ALLOWED_DIMENSIONS.contains(dimensions)) {
			throw new IllegalArgumentException("dimensions doit valoir 128, 256, 512 ou 768");
		}
	}
}
