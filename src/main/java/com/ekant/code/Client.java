package com.ekant.code;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class Client {
    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // Option 1: Start 5 containers with ONE request (using count parameter)
        HttpRequest request = HttpRequest.newBuilder()
                .uri(new URI("http://localhost:8080/db?action=start"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        System.out.println("Status: " + response.statusCode());
        System.out.println("Response: \n" + response.body());

        // separate requests
        /*
        for (int i = 0; i < 5; i++) {
            HttpRequest loopRequest = HttpRequest.newBuilder()
                    .uri(new URI("http://localhost:8080/db?action=start"))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> loopResponse = client.send(loopRequest, HttpResponse.BodyHandlers.ofString());
            System.out.println("Container " + (i + 1) + ": " + loopResponse.body());
        }
        */
    }
}
