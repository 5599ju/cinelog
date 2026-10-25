package fr.uge.cinelog.llm;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LlmPropertiesTest {
    private static final Path MODEL = Path.of("models/test.gguf");

    @Test
    void validValuesAreKept() {
        var props = new LlmProperties(MODEL, 4096, 2, 0.1f, 512);
        assertEquals(MODEL, props.modelPath());
        assertEquals(4096, props.contextSize());
        assertEquals(2, props.maxParallel());
        assertEquals(0.1f, props.temperature());
        assertEquals(512, props.maxTokens());
    }

    @Test
    void nullModelPathIsRejected() {
        assertThrows(NullPointerException.class, () -> new LlmProperties(null, 4096, 2, 0.1f, 512));
    }

    @Test
    void tooSmallContextIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new LlmProperties(MODEL, 100, 2, 0.1f, 50));
    }

    @Test
    void zeroParallelIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new LlmProperties(MODEL, 4096, 0, 0.1f, 512));
    }

    @Test
    void temperatureOutOfRangeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new LlmProperties(MODEL, 4096, 2, 3f, 512));
    }

    @Test
    void maxTokensGreaterThanContextIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new LlmProperties(MODEL, 4096, 2, 0.1f, 5000));
    }
}