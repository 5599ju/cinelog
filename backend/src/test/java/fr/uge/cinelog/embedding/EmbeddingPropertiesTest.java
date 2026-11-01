package fr.uge.cinelog.embedding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EmbeddingPropertiesTest {
	private static final Path MODEL = Path.of("models/test.gguf");

	@Test
	void validValuesAreKept() {
		var props = new EmbeddingProperties(MODEL, 2, 512);
		assertEquals(MODEL, props.modelPath());
		assertEquals(2, props.maxParallel());
		assertEquals(512, props.dimensions());
	}

	@Test
	void nullModelPathIsRejected() {
		assertThrows(NullPointerException.class, () -> new EmbeddingProperties(null, 2, 512));
	}

	@Test
	void noSlotIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> new EmbeddingProperties(MODEL, 0, 512));
	}

	// Seules les tailles pour lesquelles EmbeddingGemma a été entraîné.
	@ParameterizedTest
	@ValueSource(ints = { 0, 100, 300, 1024 })
	void unsupportedDimensionsAreRejected(int dimensions) {
		assertThrows(IllegalArgumentException.class, () -> new EmbeddingProperties(MODEL, 2, dimensions));
	}
}
