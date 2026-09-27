package fr.uge.cinelog.llm;

import java.util.concurrent.CompletableFuture;

public interface LlmClient {
	CompletableFuture<LlmResponse> complete(String prompt);
}
