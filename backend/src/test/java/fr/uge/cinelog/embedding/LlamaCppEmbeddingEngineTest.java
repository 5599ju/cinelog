package fr.uge.cinelog.embedding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("llm")
class LlamaCppEmbeddingEngineTest {
	private static final Path MODEL = Path.of("models/embeddinggemma-300M-Q8_0.gguf");
	private static LlamaCppEmbeddingEngine engine;

	@BeforeAll
	static void loadModel() {
		assumeTrue(Files.isRegularFile(MODEL), "modele absent, tests ignores");
		engine = new LlamaCppEmbeddingEngine(new EmbeddingProperties(MODEL, 1, 512));
	}

	@AfterAll
	static void closeModel() {
		if (engine != null) {
			engine.close();
		}
	}

	private static float[] vector(String text) {
		return Vectors.truncate(engine.embed(text), 512);
	}

	@Test
	void vectorHas768ComponentsAndUnitNorm() {
		var v = engine.embed("title: none | text: A man discovers the world is a simulation.");
		assertEquals(EmbeddingProperties.MODEL_DIMENSIONS, v.length);
		assertEquals(1, Vectors.dot(v, v), 1e-3);
	}

	@Test
	void closeMeaningsGiveCloseVectors() {
		var query = vector("task: search result | query: a hacker learns that reality is fake");
		var matrix = vector("title: The Matrix | text: A computer hacker learns that his world is a simulation.");
		var toyStory = vector("title: Toy Story | text: Toys come to life when their owner leaves the room.");
		assertTrue(Vectors.dot(query, matrix) > Vectors.dot(query, toyStory));
	}

	@Test
	void nullTextIsRejected() {
		assertThrows(NullPointerException.class, () -> engine.embed(null));
	}
}
