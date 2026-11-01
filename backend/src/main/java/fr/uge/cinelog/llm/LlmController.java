package fr.uge.cinelog.llm;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.uge.cinelog.llm.LlmService.Answer;

// Endpoints de test de Qwen. Une réponse prend de quelques secondes à une minute (CPU).
@RestController
@RequestMapping("/api/llm")
public class LlmController {
	private final LlmService service;

	// Corps JSON des requêtes : {"question": "..."}
	public record Question(String question) {}

	public LlmController(LlmService service) {
		this.service = service;
	}

	// POST /api/llm/ask : la question seule, sans la base.
	@PostMapping("/ask")
	public Answer ask(@RequestBody Question body) {
		return service.ask(body.question());
	}

	// POST /api/llm/chat : la question avec les titres du catalogue les plus proches.
	@PostMapping("/chat")
	public Answer chat(@RequestBody Question body) {
		return service.chat(body.question());
	}
}
