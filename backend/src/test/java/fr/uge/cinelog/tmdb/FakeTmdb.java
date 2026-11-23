package fr.uge.cinelog.tmdb;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

// Faux serveur TMDb pour les tests (serveur HTTP du JDK, sur un port libre) : on lui dit quoi repondre
// pour chaque chemin, et il retient les requetes recues. Un chemin sans reponse prevue renvoie 404.
final class FakeTmdb implements AutoCloseable {
    record Reply(int status, String body, Map<String, String> headers) {
        Reply {
            Objects.requireNonNull(body);
            headers = Map.copyOf(headers);
        }
    }

    private final HttpServer server;
    private final Map<String, Deque<Reply>> replies = new ConcurrentHashMap<>();
    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final List<String> authorizations = new CopyOnWriteArrayList<>();

    FakeTmdb() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", this::handle);
        server.start();
    }

    String baseUrl() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    // Reponses successives pour ce chemin (sans la query) ; la derniere est rejouee ensuite.
    void reply(String path, Reply... answers) {
        replies.put(path, new ArrayDeque<>(List.of(answers)));
    }

    void reply(String path, String json) {
        reply(path, new Reply(200, json, Map.of()));
    }

    // Requetes recues : chemin + query, ex. "/find/tt1375666?external_source=imdb_id"
    List<String> requests() {
        return List.copyOf(requests);
    }

    List<String> authorizations() {
        return List.copyOf(authorizations);
    }

    void reset() {
        replies.clear();
        requests.clear();
        authorizations.clear();
    }

    private void handle(HttpExchange exchange) throws IOException {
        requests.add(exchange.getRequestURI().toString());
        authorizations.add(exchange.getRequestHeaders().getFirst("Authorization"));
        var reply = next(exchange.getRequestURI().getPath());
        var body = reply.body().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        reply.headers().forEach((name, value) -> exchange.getResponseHeaders().add(name, value));
        exchange.sendResponseHeaders(reply.status(), body.length == 0 ? -1 : body.length);
        try (var out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    private Reply next(String path) {
        var queue = replies.get(path);
        if (queue == null) {
            return new Reply(404, "{\"status_message\":\"not found\"}", Map.of());
        }
        synchronized (queue) {
            return queue.size() > 1 ? queue.poll() : queue.peek();
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
