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



### Import du catalogue IMDb

1. Télécharger les datasets IMDb à partir du site: https://data.imdb.com/non-commercial-datasets/
   - title.basics.tsv
   - title.ratings.tsv
   - title.episode.tsv
   - title.principals.tsv
   - name.basics.tsv
2. Les décompresser et les placer dans `data/` à la racine du projet.
3. Depuis `backend/`, exécuter :

```bash
java -cp ~/.m2/repository/com/h2database/h2/2.4.240/h2-2.4.240.jar org.h2.tools.RunScript \
  -url "jdbc:h2:file:./db/cinelog" \
  -user sa \
  -script scripts/import-imdb.sql \
  -showResults
```

Pour ouvrir l'interface SQL:

```bash
java -cp ~/.m2/repository/com/h2database/h2/2.4.240/h2-2.4.240.jar org.h2.tools.Shell \
  -url "jdbc:h2:file:./db/cinelog" \
  -user sa
```