# CineLog

CineLog est une application web permettant de gérer une bibliothèque de films et séries à l'aide d'un assistant IA.

L'utilisateur peut notamment :

* rechercher et découvrir des films et séries ;
* gérer sa watchlist (`À voir`, `En cours`, `Vu`) ;
* noter ses films et enregistrer ses dates de visionnage ;
* demander à l'assistant IA de modifier sa bibliothèque.

## Technologies

* **Backend** : Java, Spring Boot, JPA
* **Base de données** : H2
* **Frontend** : Vue.js, Nuxt.UI
* **Build** : Maven
* **Données cinématographiques** : IMDb Non-Commercial Datasets, TMDb API Reference

## Lancer le projet

### Backend

**Prérequis** : Java et Maven installés.

Depuis le dossier `backend/` :

```bash
mvn spring-boot:run
```


### Frontend

**Prérequis** : Java et Maven installés.

Depuis le dossier `frontend/` :

```bash
npm install
npm run dev
```

Le frontend sera accessible à l'adresse indiquée par Nuxt dans le terminal.

