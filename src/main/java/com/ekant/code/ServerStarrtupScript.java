package com.ekant.code;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.helidon.webserver.WebServer;
import io.helidon.webserver.http.HttpRouting;
import io.helidon.webserver.http.ServerRequest;
import io.helidon.webserver.http.ServerResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ServerStarrtupScript {

    // Keep track of containers per orgId
    private static final Map<String, GenericContainer<?>> ORG_CONTAINERS = new ConcurrentHashMap<>();

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Logger LOGGER = LoggerFactory.getLogger(ServerStarrtupScript.class);

    private static final String USER = "admin";
    private static final String PASSWORD = "admin";
    private static final int INTERNAL_PORT = 59307;

    public static void main(String[] args) {
        WebServer server = WebServer.builder()
                .routing(ServerStarrtupScript::routing)
                .port(8080)
                .build();

        server.start();
        System.out.println("Helidon server running at http://localhost:8080");
    }

    private static void routing(HttpRouting.Builder routing) {
        routing.post("/db", ServerStarrtupScript::dbHandler);
    }

    private static void dbHandler(ServerRequest req, ServerResponse res) {
        String orgId = req.query().first("orgId").orElse("0");

        try {
            // Parse request JSON
            String body = req.content().as(String.class);
            JsonNode json = MAPPER.readTree(body);

            String clusterName = json.get("clusterName").asText();
            String script = json.get("startUpScript").asText();

            // Ensure container exists for this org
            GenericContainer<?> flightSql = ORG_CONTAINERS.computeIfAbsent(orgId, id -> {
                GenericContainer<?> c = new GenericContainer<>("flight-sql-duckdb:latest")
                        .withExposedPorts(INTERNAL_PORT) // random free port on host
                        .withCommand("--conf", "useEncryption=false")
                        .withLogConsumer(new Slf4jLogConsumer(LOGGER))
                        .waitingFor(Wait.forLogMessage("Flight Server is up: Listening on .*", 1))
                        .withCopyFileToContainer(
                                MountableFile.forHostPath(Paths.get("example/data")),
                                "/data"
                        );
                c.start();
                try {
                    Thread.sleep(5000); // let it warm up
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return c;
            });

            // Get mapped host + port
            String host = flightSql.getHost();
            Integer port = flightSql.getMappedPort(INTERNAL_PORT);

            // JDBC URL for this org's container
            String jdbcUrl = String.format(
                    "jdbc:arrow-flight-sql://%s:%d?database=memory&useEncryption=0&user=%s&password=%s",
                    host, port, USER, PASSWORD
            );

            List<Map<String, Object>> statementResults = new ArrayList<>();

            try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
                String[] statements = script.split(";");
                for (String stmt : statements) {
                    String trimmed = stmt.trim();
                    if (!trimmed.isEmpty()) {
                        Map<String, Object> stmtResult = new HashMap<>();
                        stmtResult.put("statement", trimmed);
                        try (Statement s = conn.createStatement()) {
                            s.execute(trimmed);
                            stmtResult.put("success", true);
                        } catch (Exception e) {
                            stmtResult.put("success", false);
                            stmtResult.put("error", e.getMessage());
                        }
                        statementResults.add(stmtResult);
                    }
                }
            }

            // Build response
            Map<String, Object> response = new HashMap<>();
            response.put("orgId", orgId);
            response.put("clusterName", clusterName);
            response.put("status", "Flight SQL running");
            response.put("endpoint", host + ":" + port);
            response.put("statements", statementResults);

            res.send(MAPPER.writeValueAsString(response));

        } catch (Exception e) {
            res.status(500).send("Error: " + e.getMessage());
        }
    }
}
