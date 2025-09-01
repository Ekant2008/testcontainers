package com.ekant.code;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class ClientStartuppscript {
    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        String json = """
                {
                    "clusterName": "TestCluster",
                    "startUpScript": "CREATE TABLE abc (id INT, name VARCHAR);"
                }
                """;


        long orgId = 123;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI("http://localhost:8080/db?orgId=" + orgId))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("Status: " + response.statusCode());
        System.out.println("Response: " + response.body());
    }
}
