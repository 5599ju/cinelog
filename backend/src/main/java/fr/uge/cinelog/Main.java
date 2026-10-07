package fr.uge.cinelog;
// Outil qui démarre l'application Spring
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
// Annotation qui active la configuration automatique de Spring
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Dit à Spring : "l'application commence ici".
// Spring cherche alors automatiquement toutes les classes de ce package
// et de ses sous-dossiers (user/, movie/...) : controllers, services, etc.
@OpenAPIDefinition(info = @Info(
        title = "CineLog API",                                   // le grand titre
        version = "0.1",                                         // la petite étiquette à côté
        description = "API CineLog : recommandation de films et séries" // la phrase en dessous
))
@SpringBootApplication
public class Main {

    // Point d'entrée Java : c'est la méthode exécutée au lancement
    public static void main(String[] args) {
        // Démarre Spring et le serveur web Tomcat sur le port 8080.
        // On lui donne la classe Main pour qu'il sache d'où partir.
        SpringApplication.run(Main.class, args);
    }
}