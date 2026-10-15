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
* **Frontend** : Vue.js, Nuxt.ui
* **Build** : Maven
* **Données cinématographiques** : IMDb Non-Commercial Datasets, TMDb API Reference


## Lancer le projet

**Prérequis** : JDK 27 (`JAVA_HOME` doit pointer dessus). Maven est fourni par le wrapper (`mvnw`) et Node.js est téléchargé par Maven dans `backend/target/` : pas besoin de les installer.

### Application complète (backend + frontend buildé)

Depuis le dossier `backend/` :

```bash
./mvnw spring-boot:run
```

Maven installe Node, lance `npm install` puis `npm run build` dans `frontend/`, et copie `frontend/dist/` dans `target/classes/static/` : Spring sert alors le frontend et l'API sur http://localhost:8080 (pas de CORS).

* Documentation de l'API (Swagger UI) : http://localhost:8080/swagger-ui/index.html
* Pour ne pas rebuilder le frontend à chaque lancement : `./mvnw spring-boot:run -Dskip.installnodenpm -Dskip.npm`

### Développement du frontend (rechargement à chaud)

**Prérequis** : Node.js et npm installés. Lancer le backend comme ci-dessus, puis depuis `frontend/` :

```bash
npm install
npm run dev
```

Le frontend est accessible à l'adresse indiquée par Vite dans le terminal ; les requêtes `/api/...` sont transmises au backend (proxy de `vite.config.ts`).


---


## Base de données

### Fonctionnement

La base H2 est un fichier local, `backend/db/cinelog.mv.db` qui n'est pas versionné.
Elle est remplie de deux façons :

1. **IMDb (import unique)** : le script `backend/scripts/import-imdb.sql` crée le schéma, puis importe les fichiers IMDb de `data/`. Il garde les films, les séries et les mini-séries d'au moins 100 votes pour éviter de prendre les oeuvres trop peu connus et d'alourdir la base. Il récupère notamment leurs genres, leurs notes IMDb, leurs acteurs et leurs réalisateurs
2. **TMDb (au fil de l'eau)** : l'application complète la base avec ce que IMDb ne fournit pas (synopsis, affiche, pays, photo des personnes) :
   * automatiquement, la première fois qu'un titre ou une personne est consulté via l'API (`tmdb.enrich-on-read=true`) ;
   * en masse, avec `POST /api/tmdb/enrich?count=N` (les titres les plus votés d'abord, 500 au maximum par appel).

   Un titre déjà interrogé n'est pas redemandé à TMDb. Sans clé API, l'application fonctionne normalement, mais sans ces données.

Les identifiants sont la partie numérique des identifiants IMDb : `tt0133093` (The Matrix) devient `133093`, et `nm0634240` (Christopher Nolan) devient `634240`.

### Installation

1. **Récupérer les datasets IMDb** sur https://datasets.imdbws.com/ (documentation : https://developer.imdb.com/non-commercial-datasets/) :
   * `title.basics.tsv.gz`
   * `title.ratings.tsv.gz`
   * `title.episode.tsv.gz`
   * `title.principals.tsv.gz`
   * `name.basics.tsv.gz`

   Les décompresser dans `data/`, à la racine du projet. Ce dossier est ignoré par Git.

2. **Générer la base.** L'application doit être arrêtée. Si le jar H2 n'est pas encore dans `~/.m2`, lancer d'abord une compilation (`./mvnw compile -Dskip.installnodenpm -Dskip.npm`) pour le télécharger. Ensuite, depuis `backend/` (l'import prend plusieurs minutes) :

    ```bash
    java -cp ~/.m2/repository/com/h2database/h2/2.5.250/h2-2.5.250.jar org.h2.tools.RunScript \
    -url "jdbc:h2:file:./db/cinelog" \
    -user sa \
    -script scripts/import-imdb.sql \
    -showResults
    ```

   Puis créer l'utilisateur de la base utilisé par l'application (mêmes valeurs que `DB_USER` / `DB_PASSWORD` à l'étape 3) :

    ```bash
    java -cp ~/.m2/repository/com/h2database/h2/2.5.250/h2-2.5.250.jar org.h2.tools.Shell \
    -url "jdbc:h2:file:./db/cinelog" -user sa \
    -sql "CREATE USER IF NOT EXISTS <DB_USER> PASSWORD '<DB_PASSWORD>' ADMIN"
    ```

3. **Ajouter les secrets.** Créer le fichier `secrets.properties` à la racine du projet (ignoré par Git) avec les identifiants de la base et la clé fournie par TMDb (lien: https://www.themoviedb.org/settings/api) :

   ```properties
   DB_USER=<utilisateur H2>
   DB_PASSWORD=<mot de passe H2>
   tmdb.api-token=<API Read Access Token TMDb>
   ```

4. **Lancer le backend** depuis `backend/` avec `./mvnw spring-boot:run`.


### Tester la base

- **Tests**:
```bash
./mvnw test -Dskip.installnodenpm -Dskip.npm
```

> H2 en mode fichier n'accepte qu'un seul processus à la fois. Il faut arrêter `spring-boot:run` (et fermer le Shell H2) avant de lancer les tests ou l'import


- **API** (backend lancé, port 8080 par défaut) :

```bash
curl http://localhost:8080/api/titles/133093                  # un titre (enrichi par TMDb à la 1re consultation)
curl "http://localhost:8080/api/titles?title=the%20matrix"    # recherche par titre exact, sans tenir compte de la casse
curl "http://localhost:8080/api/titles/search?q=matrix"       # titres contenant le texte, 20 au plus, les plus votés d'abord
curl http://localhost:8080/api/persons/634240                 # une personne
curl "http://localhost:8080/api/persons?name=christopher%20nolan"
curl http://localhost:8080/api/persons/634240/titles          # titres d'une personne
curl -X POST "http://localhost:8080/api/tmdb/enrich?count=100"  # enrichissement TMDb en masse
```

- **SQL** : quand l'application est arrêtée, on peut utiliser le Shell H2 :

```bash
java -cp ~/.m2/repository/com/h2database/h2/2.5.250/h2-2.5.250.jar org.h2.tools.Shell \
-url "jdbc:h2:file:./db/cinelog" \
-user <DB_USER> -password <DB_PASSWORD>
```