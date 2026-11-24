package fr.uge.cinelog.embedding;

import java.nio.file.Files;
import java.util.Objects;
import java.util.concurrent.Semaphore;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import net.ladenthin.llama.LlamaModel;
import net.ladenthin.llama.args.PoolingType;
import net.ladenthin.llama.parameters.ModelParameters;

// EmbeddingGemma chargé par llama.cpp
@Component
@ConditionalOnProperty(name = "cinelog.ai.models.enabled", havingValue = "true", matchIfMissing = true)
public final class LlamaCppEmbeddingEngine implements EmbeddingEngine, AutoCloseable {
	// Contexte d'EmbeddingGemma : un synopsis (4000 caractères au plus)
	private static final int CONTEXT_PER_SLOT = 2048;

	private final LlamaModel model;
	private final Semaphore slots;

	public LlamaCppEmbeddingEngine(EmbeddingProperties properties) {
		Objects.requireNonNull(properties);
		if (!Files.isRegularFile(properties.modelPath())) {
			throw new IllegalStateException("Modele introuvable : " + properties.modelPath().toAbsolutePath());
		}
		var params = new ModelParameters();
		params.setModel(properties.modelPath().toString());
		params.enableEmbedding();
		// Moyenne des vecteurs de chaque token : la méthode prévue par EmbeddingGemma.
		params.setPoolingType(PoolingType.MEAN);
		// Le contexte est partagé entre les slots : chacun garde CONTEXT_PER_SLOT tokens.
		params.setParallel(properties.maxParallel());
		params.setCtxSize(CONTEXT_PER_SLOT * properties.maxParallel());
		// En mode embedding, un texte doit passer en un seul lot physique (ubatch, 512 par défaut)
		// Sinon llama.cpp refuse les synopsis de plus de 512 tokens : "input is too large to process"
		params.setBatchSize(CONTEXT_PER_SLOT);
		params.setUbatchSize(CONTEXT_PER_SLOT);
		this.model = new LlamaModel(params);
		this.slots = new Semaphore(properties.maxParallel(), true);
	}

	@Override
	public float[] embed(String text) {
		Objects.requireNonNull(text);
		try {
			slots.acquire();
			try {
				return model.embed(text);
			} finally {
				slots.release();
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Calcul d'embedding interrompu", e);
		}
	}

	@Override
	public void close() {
		model.close();
	}
}
