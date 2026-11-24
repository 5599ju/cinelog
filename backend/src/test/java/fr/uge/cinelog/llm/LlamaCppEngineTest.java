package fr.uge.cinelog.llm;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

// Charge le vrai modèle, lance seulement avec mvnw test -Pllm
@Tag("llm")
class LlamaCppEngineTest {
    private static final Path MODEL = Path.of("models/Qwen3-4B-Instruct-2507-Q4_K_M.gguf");
    private static LlamaCppEngine engine;

    @BeforeAll
    static void loadModel() {
        assumeTrue(Files.isRegularFile(MODEL), "modele absent, tests ignores");
        engine = new LlamaCppEngine(new LlmProperties(MODEL, 2048, 2, 0.1f, 32));
    }

    @AfterAll
    static void closeModel() {
        if (engine != null) {
            engine.close();
        }
    }

    @Test
    void answersInFreeText() {
        var answer = engine.complete("Tu es un assistant de films.", "Dis bonjour.", "");
        System.out.println("Reponse : " + answer);
        assertFalse(answer.isBlank());
    }

    @Test
    void grammarForcesTheFormat() {
        var answer = engine.complete("Reponds par oui ou non.", "Le film Titanic existe-t-il ?",
                "root ::= \"oui\" | \"non\"");
        System.out.println("Reponse contrainte : " + answer);
        assertTrue(answer.equals("oui") || answer.equals("non"));
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThrows(NullPointerException.class, () -> engine.complete(null, "x", ""));
        assertThrows(NullPointerException.class, () -> engine.complete("x", null, ""));
        assertThrows(NullPointerException.class, () -> engine.complete("x", "x", null));
    }

    @Test
    void parallelRequestsAreAllAnswered() throws InterruptedException, ExecutionException {
        var start = System.nanoTime();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {//liste de thread qui vas nous permettre de lancer et attendre les thread
            var futures = new ArrayList<Future<String>>(); // Future c'est comme les promise en js 
            for (var i = 0; i < 6; i++) {
                futures.add(executor.submit(() -> engine.complete("Tu es concis.", "Cite un film.", "")));
                //stocke et lance le thread 
            }
            for (var future : futures) {
            // si la tache a plante, get() lance une exception et le test echoue.
            // assertFalse(isBlank()) verifie que la reponse n'est pas vide.
                assertFalse(future.get().isBlank());
            
            }
        }
        System.out.printf("6 requetes en %.1f s%n", (System.nanoTime() - start) / 1e9);
    }
}
