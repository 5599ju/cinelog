package fr.uge.cinelog;

import fr.uge.cinelog.embedding.EmbeddingEngine;
import fr.uge.cinelog.llm.LlmEngine;
import java.net.URI;
import java.util.Objects;
import java.util.Random;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

public final class TestApp implements AutoCloseable {

    // Faux LLM, répond toujours l'action HELP
    static final LlmEngine FAKE_LLM = (_, _, _) -> """
            {"actions":[{"type":"HELP"}]}""";

    // Faux embedding
    static final EmbeddingEngine FAKE_EMBEDDING = text -> {
        var random = new Random(text.hashCode());
        var vector = new float[768];
        for (var i = 0; i < vector.length; i++) {
            vector[i] = (float) random.nextGaussian();
        }
        return vector;
    };

    //context spring démarrée, avec tous les objets crées par spring
    private final ConfigurableApplicationContext context;

    public TestApp(String dbName) {
        Objects.requireNonNull(dbName);
        //va remplacer les valeur deja existant dans porperties par ceux la
        var application = new SpringApplication(CinelogApplication.class);
        // les faux moteurs remplacent les modeles llama.cpp (plusieurs Go, longs a charger)
        application.addInitializers(spring -> {
            spring.getBeanFactory().registerSingleton("fakeLlm", FAKE_LLM);
            spring.getBeanFactory().registerSingleton("fakeEmbedding", FAKE_EMBEDDING);
        });
        context = application.run(
                "--spring.datasource.url=jdbc:h2:mem:" + dbName + ";DB_CLOSE_DELAY=-1",//bd en memoire vide , reste en vie tant que l'appli tourne
                "--spring.datasource.username=sa",
                "--spring.datasource.password=",
                "--spring.jpa.hibernate.ddl-auto=create-drop",//cree bd au demarrage et supprime à l'arret
                "--server.port=0",//port au hasard
                "--cinelog.startup.complete-data=false",//pas de complétion TMDb/embeddings au démarrage
                "--cinelog.ai.models.enabled=false"//pas de chargement des modeles llama.cpp
                );
    }
    //demande class que spring creer automatiquement comme les fichier class repo
    public <T> T bean(Class<T> type) {
        return context.getBean(type);
    }
    //pour creer l'uri automatiqument avec le port donnée au hasard
    public URI uri(String path) {
        var port = context.getEnvironment().getProperty("local.server.port");
        return URI.create("http://localhost:" + port + path);
    }
    //execute des requetes SQL dans la bdd de test (ex : inserer des titres, la classe Title n'a pas de setters)
    public void sql(String... statements) {
        var jdbc = bean(JdbcTemplate.class);
        for (var statement : statements) {
            jdbc.execute(statement);
        }
    }

    //arrete spring et supp la bdd
    @Override
    public void close() {
        context.close();
    }
}
