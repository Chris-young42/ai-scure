package com.aegisops.sdk;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

public class AegisWsClient {

    private final SdkConfig config;

    public AegisWsClient(SdkConfig config) {
        this.config = config;
    }

    public WebSocket connect(WebSocket.Listener listener) {
        String instanceKey = config.tenantId() + ":" + config.projectId() + ":" + config.instanceId();
        String endpoint = config.wsUrl() + "?instanceKey=" + instanceKey;
        return HttpClient.newHttpClient()
            .newWebSocketBuilder()
            .header("Authorization", "Bearer " + config.instanceKey())
            .buildAsync(URI.create(endpoint), listener)
            .join();
    }

    public static class SimpleListener implements WebSocket.Listener {
        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            webSocket.request(1);
            return null;
        }
    }
}
