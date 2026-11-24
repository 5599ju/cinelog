# CineLog

CineLog est une application web permettant de proposer des recommandations de films et séries et de gérer sa watchlist à l'aide d'un assistant IA.


L'utilisateur peut:

* rechercher un film ou une série par son titre et ouvrir sa fiche (synopsis, genres, acteurs, réalisateurs, note IMDb)
* naviguer d'une fiche à l'autre : d'un film vers ses acteurs, d'un acteur vers ses autres films
* gérer sa watchlist (Statut `À voir`, `En cours`, `Vu`)
* noter ses films et enregistrer ses dates de visionnage
* importer son historique Netflix (fichier `.csv`) : les titres vus sont ajoutés en `Vu` avec leur date. Quand plusieurs titres portent le même nom, l'application demande lequel choisir.
* demander à l'assistant IA de:
  * modifier la watchlist en langage naturel : ajouter, retirer, changer le statut, noter, plusieurs actions dans un même message
  * obtenir les informations d'un titre, ou les titres d'un acteur ou d'un réalisateur
  * retrouver un titre à partir d'une description de son histoire (« le film où un hacker découvre que le monde est une simulation »)
  * trouver des titres similaires à un titre donné
  * recevoir des recommandations à partir des titres qu'il a aimés (notés 4 ou 5)
  * découvrir des titres très différents de ce qu'il regarde d'habitude, connus ou peu connus
  * filtrer chaque recherche par type (film ou série), genre, pays et années
  * annuler une action de l'assistant avec le lien « Annuler » sous sa réponse


Le catalogue compte environ 190 000 films et séries, issus d'IMDb et complétés par TMDb (synopsis, affiches, pays).

## Technologies

* **Backend** : Java, Spring Boot, JPA
* **Base de données** : H2
* **Frontend** : Vue.js, Nuxt.ui
* **Build** : Maven
* **Données cinématographiques** : IMDb Non-Commercial Datasets, TMDb API Reference


## Lancer le projet

**Prérequis** : JDK 27 
Rqe: Maven est fourni par le wrapper (`mvnw`) et Node.js est téléchargé par Maven dans `backend/target/` 
### Application complète (backend + frontend buildé)

Depuis le dossier `backend/` :

```bash
./mvnw spring-boot:run
```

Maven installe Node, lance `npm install` puis `npm run build` dans `frontend/`, et copie `frontend/dist/` dans `target/classes/static/` : Spring sert alors le frontend et l'API sur http://localhost:8080 (pas de CORS).

* Documentation de l'API (Swagger UI) : http://localhost:8080/swagger-ui/index.html
* Pour ne pas rebuilder le frontend à chaque lancement : `./mvnw spring-boot:run -Dskip.installnodenpm -Dskip.npm`

### Front-end

**Prérequis** : Node.js et npm installés. Lancer le backend comme ci-dessus, puis depuis `frontend/` :

```bash
npm install
npm run dev
```

Le frontend est accessible à l'adresse indiquée par Vite dans le terminal ; les requêtes `/api/...` sont transmises au backend (proxy de `vite.config.ts`).


---
## LLM

L'assistant fonctionne entièrement en local, sans service externe. Il utilise deux modèles exécutés par llama.cpp, à placer dans `backend/models/` :

| Modèle | Rôle |
|---|---|
| `Qwen3-4B-Instruct-2507-Q4_K_M.gguf` | traduit le message de l'utilisateur en actions JSON (`ADD`, `RECOMMEND`, `DISCOVER`...). Une grammaire GBNF garantit un JSON valide. |
| `embeddinggemma-300M-Q8_0.gguf` | calcule un vecteur pour chaque titre (genres + synopsis), utilisé pour la recherche par le sens, les titres similaires et les recommandations. |


---
## Base de données

### Fonctionnement

La base H2 est un fichier local, `backend/db/cinelog.mv.db` qui n'est pas versionné.
Elle est remplie en deux temps : l'import SQL, puis l'application au démarrage.

1. **Import** : le script `backend/scripts/import.sql` crée le schéma, puis lit les fichiers de `data/` :
   * **IMDb** : les films et les séries d'au moins 100 votes (pour éviter les oeuvres trop peu connues et alourdir la base), avec leurs genres, leurs notes IMDb, leurs acteurs et leurs réalisateurs
   * **données TMDb des films** (`TMDB_all_movies.csv`) : le synopsis (en anglais), l'affiche et les pays d'environ 97 % des films, sans appel à l'API TMDb. Le fichier .csv contient seulement les données des films et non pas des séries.
2. **API TMDb** : l'application complète ce que IMDb et le CSV ne fournissent pas, en anglais (`tmdb.language=en-US`) :
   * **titres restants** (les séries et les films absents du CSV, environ 46 000) : au démarrage, une tâche de fond les complète tous dans la base, un à un, les plus votés d'abord. Elle n'envoie jamais d'appels simultanés et fait une pause si TMDb renvoie une erreur 429 (limite d'environ 50 requêtes/s par IP).
3. **Embeddings** : une fois TMDb terminé, la même tâche de fond calcule, avec le modèle EmbeddingGemma (`backend/models/`), le vecteur de chaque titre qui a un synopsis et n'en a pas encore (table `title_embedding`). Le texte vectorisé est le titre, les genres et le synopsis. Un titre qui échoue (par exemple un texte trop long pour le modèle) est ignoré sans bloquer les autres.

Les deux tâches reprennent là où elles s'étaient arrêtées : après une coupure, il suffit de relancer l'application. Leur avancement s'affiche dans la console. `cinelog.startup.complete-data=false` les désactive. Les vecteurs servent à la recherche par le sens (`GET /api/embeddings/search?q=...`).


Remarque: Les identifiants sont la partie numérique des identifiants IMDb. Par exemple, `tt0133093` (The Matrix) devient `133093`, et `nm0634240` (Christopher Nolan) devient `634240`.

### Installation

1. **Récupérer les datasets IMDb** sur https://datasets.imdbws.com/ (documentation : https://developer.imdb.com/non-commercial-datasets/) :
   * `title.basics.tsv.gz`
   * `title.ratings.tsv.gz`
   * `title.episode.tsv.gz`
   * `title.principals.tsv.gz`
   * `name.basics.tsv.gz`

   Les décompresser dans `data/`, à la racine du projet. Ce dossier est ignoré par Git.

   Télécharger le fichier .csv contenant les données TMDb (imdb_id, overview, production_country, poster_path) des films à partir de: https://www.kaggle.com/datasets/alanvourch/tmdb-movies-daily-updates

2. **Ajouter les secrets.** Créer le fichier `secrets.properties` à la racine du projet (ignoré par Git) avec les identifiants de la base et la clé fournie par TMDb (https://www.themoviedb.org/settings/api) :

   ```properties
   DB_USER=<utilisateur H2>
   DB_PASSWORD=<mot de passe H2>
   tmdb.api-token=<API Read Access Token TMDb>
   ```
   
3. **Générer la base.** L'application doit être arrêtée. Si le jar H2 n'est pas encore dans `~/.m2`, lancer d'abord une compilation (`./mvnw compile -Dskip.installnodenpm -Dskip.npm`) pour le télécharger. Ensuite, depuis `backend/`:

    ```bash
    java -cp ~/.m2/repository/com/h2database/h2/2.5.250/h2-2.5.250.jar org.h2.tools.RunScript \
    -url "jdbc:h2:file:./db/cinelog" \
    -user <DB_USER> -password <DB_PASSWORD> \
    -script scripts/import.sql \
    -showResults
    ```

   Au premier lancement de l'application, la complétion TMDb des séries puis le calcul des embeddings démarrent tout seuls (plusieurs heures au total). L'application reste utilisable pendant ce temps.

4. **Lancer le backend** depuis `backend/` avec `./mvnw spring-boot:run`.


### Tester la base

- **Tests** :
```bash
./mvnw test -Dskip.installnodenpm -Dskip.npm         # tests rapides : sans les modèles
./mvnw test -Dskip.installnodenpm -Dskip.npm -Pllm   # tests des vrais modèles (tag "llm")
```

Les tests démarrent Spring avec une base H2 en mémoire et un petit catalogue (`Catalog`). Les modèles sont remplacés par de faux moteurs (`TestApp`) : un faux LLM qui répond toujours `HELP` et un faux embedding déterministe.
Seuls `LlamaCppEngineTest` et `LlamaCppEmbeddingEngineTest` chargent les vrais modèles

> H2 en mode fichier n'accepte qu'un seul processus à la fois. Il faut arrêter `spring-boot:run` (et fermer le Shell H2) avant de lancer les tests ou l'import


- **API** (backend lancé, port 8080 par défaut) :

```bash
curl http://localhost:8080/api/titles/133093                  # un titre
curl "http://localhost:8080/api/titles/search?q=matrix"       # titres contenant le texte, 20 au plus, les plus votés d'abord
curl http://localhost:8080/api/persons/634240                 # une personne
curl "http://localhost:8080/api/persons?name=christopher+nolan"
curl http://localhost:8080/api/persons/634240/titles          # titres d'une personne, les plus votés d'abord
curl -G http://localhost:8080/api/embeddings/search --data-urlencode "q=a hacker discovers reality is a simulation"  # recherche par le sens, 10 titres
```

- **SQL** : quand l'application est arrêtée, on peut utiliser le Shell H2 :

```bash
java -cp ~/.m2/repository/com/h2database/h2/2.5.250/h2-2.5.250.jar org.h2.tools.Shell \
-url "jdbc:h2:file:./db/cinelog" \
-user <DB_USER> -password <DB_PASSWORD>
```