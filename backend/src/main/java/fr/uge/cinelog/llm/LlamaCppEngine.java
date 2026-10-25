package fr.uge.cinelog.llm;

import net.ladenthin.llama.LlamaModel;
import net.ladenthin.llama.parameters.InferenceParameters;
import net.ladenthin.llama.parameters.ModelParameters;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.util.Objects;
import java.util.concurrent.Semaphore;

@Component
public final class LlamaCppEngine implements LlmEngine, AutoCloseable {
    private final LlmProperties properties;
    private final LlamaModel model;
    private final Semaphore slots;


    public LlamaCppEngine(LlmProperties properties) {
        this.properties = Objects.requireNonNull(properties);
        if (!Files.isRegularFile(properties.modelPath())) { //true si le fichier existe à ce chemin
            throw new IllegalStateException("Modele introuvable : " + properties.modelPath().toAbsolutePath());
        }
        var params = new ModelParameters();
        params.setModel(properties.modelPath().toString());
        params.setCtxSize(properties.contextSize());
        this.model = new LlamaModel(params);
        this.slots = new Semaphore(properties.maxParallel(), true);
    }

    @Override
    public String complete(String systemPrompt, String userMessage, String grammar) {
        Objects.requireNonNull(systemPrompt);
        Objects.requireNonNull(userMessage);
        Objects.requireNonNull(grammar);
        try {
            slots.acquire();//si le compteur > 0 , compteur --
            try {
                return generate(systemPrompt, userMessage, grammar);
            } finally {
                slots.release();// compteur ++
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Generation interrompue", e);
        }
    }

    private String generate(String systemPrompt, String userMessage, String grammar) {
        var params = new InferenceParameters(chatPrompt(systemPrompt, userMessage));
        params.withTemperature(properties.temperature());
        params.withNPredict(properties.maxTokens());
        if (!grammar.isEmpty()) {//ce que l'ia doit respecter comme model
            params = params.withGrammar(grammar);
        }
        return model.complete(params).strip(); //envoi la question et attend la reponse , strip nettoie enn retirant les retour a la ligne
    }

    private static String chatPrompt(String systemPrompt, String userMessage) {
        return "<|im_start|>system\n" + systemPrompt + "<|im_end|>\n"
                + "<|im_start|>user\n" + userMessage + "<|im_end|>\n"
                + "<|im_start|>assistant\n";
    }
    //systemprompt cest le context et usermessage le message de l'utilisateur

    @Override
    public void close() {
        model.close();
    }
}