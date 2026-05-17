package com.aegisops.sdkgateway.ws;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class SdkChannelHandler extends TextWebSocketHandler {

    private static final String INSTANCE_KEY_ATTR = "instanceKey";
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SdkSessionRegistry sessionRegistry;

    public SdkChannelHandler(SdkSessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String instanceKey = getInstanceKey(session);
        if (instanceKey != null) {
            sessionRegistry.register(instanceKey, session);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String instanceKey = getInstanceKey(session);
        if (instanceKey == null) {
            return;
        }
        JsonNode root = objectMapper.readTree(message.getPayload());
        String messageType = root.path("messageType").asText("");
        if ("heartbeat.ping".equals(messageType)) {
            sessionRegistry.touchHeartbeat(instanceKey);
            String pong = objectMapper.writeValueAsString(Map.of("messageType", "heartbeat.pong"));
            session.sendMessage(new TextMessage(pong));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String instanceKey = getInstanceKey(session);
        if (instanceKey != null) {
            sessionRegistry.unregister(instanceKey);
        }
    }

    private String getInstanceKey(WebSocketSession session) {
        Object key = session.getAttributes().get(INSTANCE_KEY_ATTR);
        return key == null ? null : String.valueOf(key);
    }
}