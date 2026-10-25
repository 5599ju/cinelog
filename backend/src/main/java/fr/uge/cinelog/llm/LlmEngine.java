package fr.uge.cinelog.llm;

@FunctionalInterface
public interface LlmEngine {
    String complete(String systemPrompt, String userMessage, String grammar);

}
