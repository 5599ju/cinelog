package fr.uge.cinelog.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;
import java.util.Objects;

@ConfigurationProperties(prefix = "cinelog.ai.llm")
public record LlmProperties(Path modelPath, int contextSize, int maxParallel,
                            float temperature, int maxTokens) {

    public LlmProperties {
        Objects.requireNonNull(modelPath, "cinelog.ai.llm.model-path manquant");
        if (contextSize < 512) {
            throw new IllegalArgumentException("context-size doit etre >= 512");
        }
        if (maxParallel < 1) {
            throw new IllegalArgumentException("max-parallel doit etre >= 1");
        }
        if (temperature < 0 || temperature > 2) {
            throw new IllegalArgumentException("temperature doit etre entre 0 et 2");
        }
        if (maxTokens < 1 || maxTokens >= contextSize) {
            throw new IllegalArgumentException("max-tokens doit etre entre 1 et context-size");
        }
    }
}