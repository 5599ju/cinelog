package fr.uge.cinelog.llm;

import java.util.List;

public record LlmResponse(String text, List<ToolCall> toolCalls) {
}
