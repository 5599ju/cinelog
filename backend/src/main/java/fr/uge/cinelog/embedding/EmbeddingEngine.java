package fr.uge.cinelog.embedding;

// Calcule le vecteur d'un texte (768 composantes pour EmbeddingGemma, de norme 1).
@FunctionalInterface
public interface EmbeddingEngine {
	float[] embed(String text);
}
