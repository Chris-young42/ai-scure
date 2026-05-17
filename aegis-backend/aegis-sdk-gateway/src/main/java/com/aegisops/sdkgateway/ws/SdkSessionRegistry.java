package com.aegisops.sdkgateway.ws;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

@Component
public class SdkSessionRegistry {

    private final Map<String, WebSocketSession> sessionsByInstance = new ConcurrentHashMap<>();
    private final Map<String, Instant> lastHeartbeatByInstance = new ConcurrentHashMap<>();

    public void register(String instanceKey, WebSocketSession session) {
        sessionsByInstance.put(instanceKey, session);
        lastHeartbeatByInstance.put(instanceKey, Instant.now());
    }

    public void unregister(String instanceKey) {
        sessionsByInstance.remove(instanceKey);
        lastHeartbeatByInstance.remove(instanceKey);
    }

    public void touchHeartbeat(String instanceKey) {
        lastHeartbeatByInstance.put(instanceKey, Instant.now());
    }

    public Instant getLastHeartbeat(String instanceKey) {
        return lastHeartbeatByInstance.get(instanceKey);
    }

    public boolean dispatch(String instanceKey, String jsonPayload) {
        WebSocketSession session = sessionsByInstance.get(instanceKey);
        if (session == null || !session.isOpen()) {
            return false;
        }
        try {
            session.sendMessage(new TextMessage(jsonPayload));
            return true;
        } catch (IOException ex) {
            unregister(instanceKey);
            return false;
        }
    }
}