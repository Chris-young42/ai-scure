package com.aegisops.sdk;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class AegisHttpClient {

    private final HttpClient httpClient;
    private final SdkConfig config;

    public AegisHttpClient(SdkConfig config) {
        this.httpClient = HttpClient.newHttpClient();
        this.config = config;
    }

    public String register(String payloadJson) throws IOException, InterruptedException {
        return post("/sdk/v1/register", payloadJson);
    }

    public String fetchConfig() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(config.httpBaseUrl() + "/sdk/v1/config?tenantId=" + config.tenantId() +
                "&projectId=" + config.projectId() + "&instanceId=" + config.instanceId()))
            .header("Authorization", "Bearer " + config.instanceKey())
            .GET()
            .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }

    public String publishEvent(String payloadJson) throws IOException, InterruptedException {
        return post("/sdk/v1/events", payloadJson);
    }

    private String post(String path, String payloadJson) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(config.httpBaseUrl() + path))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + config.instanceKey())
            .POST(HttpRequest.BodyPublishers.ofString(payloadJson))
            .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body();
    }
}
