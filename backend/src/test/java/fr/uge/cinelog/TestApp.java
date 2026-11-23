package fr.uge.cinelog;

import java.net.URI;
import java.util.Objects;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

public final class TestApp implements AutoCloseable {

    //context c'est spring démarrée, avec tous les objet creers par spring
    private final ConfigurableApplicationContext context;

    public TestApp(String dbName) {
        Objects.requireNonNull(dbName);
        //vas remplacer les valeur deja existant dans porperties par ceux la
        context = SpringApplication.run(CinelogApplication.class,
                "--spring.datasource.url=jdbc:h2:mem:" + dbName + ";DB_CLOSE_DELAY=-1",//bd en memoire vide , reste en vie tant que l'appli tourne
                "--spring.datasource.username=sa",
                "--spring.datasource.password=",
                "--spring.jpa.hibernate.ddl-auto=create-drop",//cree bd au demarrage et supprime à l'arret
                "--server.port=0",//port au hasard
                "--cinelog.startup.complete-data=false",//pas de complétion TMDb/embeddings au démarrage
                // objets crees seulement quand un test les demande : les modeles (LLM, embeddings) ne sont
                // charges que par les tests qui s'en servent 
                "--spring.main.lazy-initialization=true");
    }
    //demande class que spring creer automatiquement comme les fichier class repo
    public <T> T bean(Class<T> type) {
        return context.getBean(type);
    }
    //pour cree l'uri automatiqument avec le port donnée au hasard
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
