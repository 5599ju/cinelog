package fr.uge.cinelog;

// Petit catalogue de test (titres, genres, personnes) insere dans la bdd en memoire de TestApp.
// Les ids sont des constantes pour que les tests puissent s'en servir.
public final class Catalog {
    public static final long INCEPTION = 1;       
    public static final long INTERSTELLAR = 2;    
    public static final long DUNE = 3;            
    public static final long KINGDOM = 4;         

    public static final long CHRISTOPHER_NOLAN = 1;
    public static final long JONATHAN_NOLAN = 2;
    public static final long LEONARDO_DICAPRIO = 3;

    private Catalog() {
        throw new AssertionError("Classe utilitaire : pas d'instance");
    }

    public static void insert(TestApp app) {
        app.sql("""
                insert into title (id, imdb_id, title, type, release_year, duration, imdb_rating, imdb_votes,
                                   episode_count, synopsis, poster_url, country) values
                (1, 'tt1375666', 'Inception', 'MOVIE', 2010, 148, 8.8, 2600000, null,
                    'A thief steals secrets through dreams.', null, 'United Kingdom, United States of America'),
                (2, 'tt0816692', 'Interstellar', 'MOVIE', 2014, 169, 8.7, 2300000, null,
                    'Explorers travel through a wormhole.', null, 'United States of America'),
                (3, 'tt0087182', 'Dune', 'MOVIE', 1984, 137, 6.3, 200000, null,
                    'A noble family controls a desert planet.', null, 'United States of America'),
                (4, 'tt6611916', 'Kingdom', 'SERIE', 2019, 45, 8.3, 90000, 12,
                    'Zombies in medieval Korea.', null, 'South Korea')
                """,
                "insert into genre (id, name) values (1, 'Sci-Fi'), (2, 'Horror'), (3, 'Adventure')",
                "insert into title_genre (title_id, genre_id) values (1, 1), (2, 1), (2, 3), (3, 1), (4, 2)",
                """
                insert into person (id, imdb_id, name) values
                (1, 'nm0634240', 'Christopher Nolan'), (2, 'nm0634300', 'Jonathan Nolan'),
                (3, 'nm0000138', 'Leonardo DiCaprio')
                """,
                """
                insert into title_person (title_id, person_id, role, ordering) values
                (1, 1, 'DIRECTOR', 1), (1, 3, 'ACTOR', 1), (2, 1, 'DIRECTOR', 1), (2, 2, 'DIRECTOR', 2)
                """);
    }
}
