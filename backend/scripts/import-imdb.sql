-- =====================================================================
-- import-imdb.sql
-- Import du catalogue IMDb dans la base H2 de CineLog.
--
-- A lancer UNE FOIS, application Spring Boot arrêtée, depuis backend/ :
--
--   java -cp <H2_JAR> org.h2.tools.RunScript \
--     -url "jdbc:h2:file:./db/cinelog" -user sa \
--     -script scripts/import-imdb.sql -showResults
--
-- Déroulement :
--   1. création des tables finales si elles n'existent pas ;
--   2. notes, puis films et séries retenus (type + seuil de votes) ;
--   3. genres déduits des titres retenus (pas de liste écrite à la main) ;
--   4. nombre d'épisodes de chaque série retenue ;
--   5. acteurs et réalisateurs des titres retenus ;
--   6. suppression des tables temporaires stg_*.
--
-- Identifiants : la clé primaire est la partie numérique de l'identifiant
-- IMDb (tt0133093 -> 133093) et l'identifiant d'origine est conservé dans
-- la colonne imdb_id.
-- synopsis, affiche et pays ne sont pas dans IMDb : ils viendront de TMDb.
-- =====================================================================


-- =====================================================================
-- 0. PARAMÈTRES
-- =====================================================================

-- Fichiers TSV : séparateur tabulation ; fieldDelimiter et escape vides
-- car les titres IMDb contiennent des guillemets non échappés.
SET @OPT = 'charset=UTF-8 fieldSeparator=' || CHAR(9) || ' fieldDelimiter= escape=';
SET @DIR = '../data/';

-- Nombre minimal de votes IMDb pour garder un film ou une série.
-- filtre pour ne pas récupérer toute la base
SET @MIN_VOTES = 10000;


-- =====================================================================
-- 1. TABLES FINALES
-- =====================================================================
-- Seules les colonnes remplies par ce script sont déclarées. Les noms et
-- types doivent correspondre aux entités JPA.

CREATE TABLE IF NOT EXISTS title (
    id            BIGINT PRIMARY KEY,
    imdb_id       VARCHAR(12)   NOT NULL UNIQUE,
    title         VARCHAR(1000) NOT NULL,
    type          VARCHAR(20)   NOT NULL,
    release_year  INTEGER,
    duration      INTEGER,
    imdb_rating   DOUBLE PRECISION,
    episode_count INTEGER
);

CREATE TABLE IF NOT EXISTS genre (
    id    BIGINT PRIMARY KEY,
    name  VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS person (
    id       BIGINT PRIMARY KEY,
    imdb_id  VARCHAR(12)  NOT NULL UNIQUE,
    name     VARCHAR(255) NOT NULL,
    role     VARCHAR(20)
);

CREATE TABLE IF NOT EXISTS title_genre (
    title_id BIGINT NOT NULL,
    genre_id BIGINT NOT NULL,
    PRIMARY KEY (title_id, genre_id),
    FOREIGN KEY (title_id) REFERENCES title(id),
    FOREIGN KEY (genre_id) REFERENCES genre(id)
);

CREATE TABLE IF NOT EXISTS title_person (
    title_id  BIGINT NOT NULL,
    person_id BIGINT NOT NULL,
    PRIMARY KEY (title_id, person_id),
    FOREIGN KEY (title_id)  REFERENCES title(id),
    FOREIGN KEY (person_id) REFERENCES person(id)
);

-- Index pour les recherches "titres d'un genre", "titres d'une personne".
CREATE INDEX IF NOT EXISTS idx_title_genre_genre   ON title_genre(genre_id);
CREATE INDEX IF NOT EXISTS idx_title_person_person ON title_person(person_id);


-- =====================================================================
-- 2. NETTOYAGE DES TABLES TEMPORAIRES D'UN ESSAI PRÉCÉDENT
-- =====================================================================

DROP TABLE IF EXISTS stg_ratings;
DROP TABLE IF EXISTS stg_basics;
DROP TABLE IF EXISTS stg_title_genre;
DROP TABLE IF EXISTS stg_episode_counts;
DROP TABLE IF EXISTS stg_principals;
DROP TABLE IF EXISTS stg_people;
DROP TABLE IF EXISTS stg_names;


-- =====================================================================
-- 3. NOTES IMDb
-- =====================================================================

CREATE TABLE stg_ratings AS
SELECT tconst,
       CAST(averageRating AS DOUBLE PRECISION) AS rating,
       CAST(numVotes AS BIGINT)                AS votes
FROM CSVREAD(@DIR || 'title.ratings.tsv', NULL, @OPT);

-- CREATE TABLE AS produit des colonnes nullables : NOT NULL avant la clé.
ALTER TABLE stg_ratings ALTER COLUMN tconst SET NOT NULL;
ALTER TABLE stg_ratings ADD PRIMARY KEY (tconst);


-- =====================================================================
-- 4. FILMS ET SÉRIES RETENUS
-- =====================================================================
-- Types gardés : movie, tvSeries, tvMiniSeries (l'enum TitleType ne
-- connaît que MOVIE et SERIE), avec au moins @MIN_VOTES votes.
-- Les '\N' d'IMDb (valeur absente) deviennent NULL.

CREATE TABLE stg_basics AS
SELECT tconst,
       CAST(SUBSTRING(tconst, 3) AS BIGINT) AS id,
       titleType,
       primaryTitle,
       NULLIF(startYear, '\N')      AS startYear,
       NULLIF(runtimeMinutes, '\N') AS runtimeMinutes,
       NULLIF(genres, '\N')         AS genres
FROM CSVREAD(@DIR || 'title.basics.tsv', NULL, @OPT) b
WHERE titleType IN ('movie', 'tvSeries', 'tvMiniSeries')
  AND (@MIN_VOTES = 0
       OR EXISTS (SELECT 1 FROM stg_ratings r
                  WHERE r.tconst = b.tconst AND r.votes >= @MIN_VOTES));

ALTER TABLE stg_basics ALTER COLUMN tconst SET NOT NULL;
ALTER TABLE stg_basics ADD PRIMARY KEY (tconst);

-- Nombre d'épisodes par série : title.episode relie chaque épisode à sa
-- série (parentTconst). On compte les lignes par série retenue ; le seuil
-- de votes ne s'applique pas aux épisodes.
CREATE TABLE stg_episode_counts AS
SELECT e.parentTconst AS tconst, COUNT(*) AS episode_count
FROM CSVREAD(@DIR || 'title.episode.tsv', NULL, @OPT) e
WHERE EXISTS (SELECT 1 FROM stg_basics b WHERE b.tconst = e.parentTconst)
GROUP BY e.parentTconst;

ALTER TABLE stg_episode_counts ALTER COLUMN tconst SET NOT NULL;
ALTER TABLE stg_episode_counts ADD PRIMARY KEY (tconst);

-- LEFT JOIN sur les notes : un titre sans note est importé avec
-- imdb_rating NULL (possible seulement quand @MIN_VOTES = 0).
-- LEFT JOIN sur les épisodes : episode_count reste NULL pour un film.
INSERT INTO title (id, imdb_id, title, type, release_year, duration, imdb_rating,
                   episode_count)
SELECT b.id,
       b.tconst,
       b.primaryTitle,
       CASE b.titleType WHEN 'movie' THEN 'MOVIE' ELSE 'SERIE' END,
       CAST(b.startYear AS INTEGER),
       CAST(b.runtimeMinutes AS INTEGER),
       r.rating,
       ec.episode_count
FROM stg_basics b
LEFT JOIN stg_ratings r ON r.tconst = b.tconst
LEFT JOIN stg_episode_counts ec ON ec.tconst = b.tconst;


-- =====================================================================
-- 5. GENRES, DÉDUITS DES TITRES RETENUS
-- =====================================================================
-- IMDb range jusqu'à 3 genres dans une seule chaîne : 'Action,Sci-Fi'.
-- On ajoute ',,,' pour avoir toujours au moins 3 virgules, puis
-- l'expression régulière isole le 1er, le 2e ou le 3e élément :
--   'Action,Sci-Fi,,,'  ->  $1 = 'Action', $2 = 'Sci-Fi', $3 = ''
-- Résultat : une ligne (titre, genre) par genre, les vides étant écartés.

CREATE TABLE stg_title_genre AS
SELECT title_id, name
FROM (
    SELECT id AS title_id,
           REGEXP_REPLACE(genres || ',,,', '^([^,]*),([^,]*),([^,]*),.*$', '$1') AS name
    FROM stg_basics WHERE genres IS NOT NULL
    UNION ALL
    SELECT id,
           REGEXP_REPLACE(genres || ',,,', '^([^,]*),([^,]*),([^,]*),.*$', '$2')
    FROM stg_basics WHERE genres IS NOT NULL
    UNION ALL
    SELECT id,
           REGEXP_REPLACE(genres || ',,,', '^([^,]*),([^,]*),([^,]*),.*$', '$3')
    FROM stg_basics WHERE genres IS NOT NULL
) parts
WHERE name <> '';

-- Chaque genre distinct une seule fois ; l'identifiant est interne à
-- CineLog (numérotation par ordre alphabétique).
INSERT INTO genre (id, name)
SELECT ROW_NUMBER() OVER (ORDER BY name), name
FROM (SELECT DISTINCT name FROM stg_title_genre) names;

INSERT INTO title_genre (title_id, genre_id)
SELECT DISTINCT tg.title_id, g.id
FROM stg_title_genre tg
JOIN genre g ON g.name = tg.name;


-- =====================================================================
-- 6. ACTEURS ET RÉALISATEURS DES TITRES RETENUS
-- =====================================================================
-- title.principals est le plus gros fichier (~95 M de lignes) : il est lu
-- une fois, et le EXISTS ne garde que les lignes des titres retenus.
-- PersonRole : actor / actress -> ACTOR, director -> DIRECTOR.

CREATE TABLE stg_principals AS
SELECT DISTINCT
       CAST(SUBSTRING(p.tconst, 3) AS BIGINT) AS title_id,
       p.nconst,
       CASE p.category WHEN 'director' THEN 'DIRECTOR' ELSE 'ACTOR' END AS role
FROM CSVREAD(@DIR || 'title.principals.tsv', NULL, @OPT) p
WHERE p.category IN ('actor', 'actress', 'director')
  AND EXISTS (SELECT 1 FROM stg_basics b WHERE b.tconst = p.tconst);

-- Person n'a qu'un rôle : une personne à la fois actrice et réalisatrice
-- est classée ACTOR (MIN('ACTOR', 'DIRECTOR') = 'ACTOR').
CREATE TABLE stg_people AS
SELECT nconst, MIN(role) AS role
FROM stg_principals
GROUP BY nconst;

ALTER TABLE stg_people ALTER COLUMN nconst SET NOT NULL;
ALTER TABLE stg_people ADD PRIMARY KEY (nconst);

-- name.basics (~14 M de lignes) : lu une fois, on ne garde que les
-- personnes présentes dans le casting.
CREATE TABLE stg_names AS
SELECT n.nconst, n.primaryName AS name
FROM CSVREAD(@DIR || 'name.basics.tsv', NULL, @OPT) n
WHERE EXISTS (SELECT 1 FROM stg_people sp WHERE sp.nconst = n.nconst);

ALTER TABLE stg_names ALTER COLUMN nconst SET NOT NULL;
ALTER TABLE stg_names ADD PRIMARY KEY (nconst);

INSERT INTO person (id, imdb_id, name, role)
SELECT CAST(SUBSTRING(sn.nconst, 3) AS BIGINT), sn.nconst, sn.name, sp.role
FROM stg_names sn
JOIN stg_people sp ON sp.nconst = sn.nconst;

-- La jointure avec stg_names écarte les personnes absentes de name.basics
-- (sinon la clé étrangère vers person échouerait).
-- DISTINCT : une personne actrice et réalisatrice du même titre n'est
-- liée qu'une fois.
INSERT INTO title_person (title_id, person_id)
SELECT DISTINCT p.title_id, CAST(SUBSTRING(p.nconst, 3) AS BIGINT)
FROM stg_principals p
JOIN stg_names sn ON sn.nconst = p.nconst;


-- =====================================================================
-- 7. NETTOYAGE
-- =====================================================================

DROP TABLE stg_ratings;
DROP TABLE stg_basics;
DROP TABLE stg_title_genre;
DROP TABLE stg_episode_counts;
DROP TABLE stg_principals;
DROP TABLE stg_people;
DROP TABLE stg_names;

-- Ferme la base en récupérant la place libérée par les tables supprimées.
SHUTDOWN COMPACT;