# CineLog

CineLog est une application web permettant de gérer une bibliothèque de films et séries à l'aide d'un assistant IA.

L'utilisateur peut notamment :

* rechercher et découvrir des films et séries ;
* gérer sa watchlist (`À voir`, `En cours`, `Vu`) ;
* noter ses films et enregistrer ses dates de visionnage ;
* demander à l'IA de modifier sa bibliothèque.

## Technologies

* **Backend** : Java, Spring Boot, JPA / Hibernate
* **Base de données** : H2
* **Frontend** : Vue / Nuxt
* **Build** : Maven

## Lancer le projet

### Backend

Prérequis : Java et Maven installés.

Depuis le dossier `cinelog` :

```bash
mvn spring-boot:run
```

Le backend démarre sur :

```text
http://localhost:8080
```

### Frontend

Depuis le dossier `frontend` :

```bash
npm install
npm run dev
```

Le frontend sera accessible à l'adresse indiquée par Nuxt dans le terminal.

## Structure

```text
cinelog/
├── src/main/java/       # Backend Java
├── src/main/resources/  # Configuration
├── src/test/            # Tests
├── frontend/            # Application Vue/Nuxt
└── pom.xml              # Configuration Maven
```
