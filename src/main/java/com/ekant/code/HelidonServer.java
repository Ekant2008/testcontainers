package com.ekant.code;

import io.helidon.webserver.WebServer;
import io.helidon.webserver.http.HttpRouting;
import io.helidon.webserver.http.ServerRequest;
import io.helidon.webserver.http.ServerResponse;
import io.helidon.http.media.jsonp.JsonpSupport;

import jakarta.json.JsonObject;
import org.testcontainers.containers.PostgreSQLContainer;

public class HelidonServer {
    private static PostgreSQLContainer<?> postgres;

    public static void main(String[] args) {
        WebServer server = WebServer.builder()
                .routing(HelidonServer::routing)
                .port(8080)
                .build();

        server.start();
        System.out.println("Helidon server running at http://localhost:8080");
    }

    private static void routing(HttpRouting.Builder routing) {
        routing.post("/start-db", HelidonServer::startDbHandler);
    }

    private static void startDbHandler(ServerRequest req, ServerResponse res) {
        if (postgres == null || !postgres.isRunning()) {
            postgres = new PostgreSQLContainer<>("postgres:17")
                    .withDatabaseName("testdb")
                     .withUsername("test")
                    .withPassword("test");
            postgres.start();
            res.send("PostgreSQL started at: " + postgres.getJdbcUrl());
        } else {
            res.send("PostgreSQL is already running at: " + postgres.getJdbcUrl());
        }
    }
}