package com.aegisops.sdkgateway.config;

import com.aegisops.sdkgateway.ws.SdkChannelHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final SdkChannelHandler sdkChannelHandler;

    public WebSocketConfig(SdkChannelHandler sdkChannelHandler) {
        this.sdkChannelHandler = sdkChannelHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(sdkChannelHandler, "/sdk/v1/channel")
            .addInterceptors(new InstanceKeyInterceptor())
            .setAllowedOrigins("*");
    }

    private static class InstanceKeyInterceptor implements HandshakeInterceptor {
        @Override
        public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes
        ) {
            String query = request.getURI().getQuery();
            if (query == null) {
                return false;
            }
            for (String pair : query.split("&")) {
                String[] kv = pair.split("=", 2);
                if (kv.length == 2 && "instanceKey".equals(kv[0])) {
                    attributes.put("instanceKey", kv[1]);
                    return true;
                }
            }
            return false;
        }

        @Override
        public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception
        ) {
        }
    }
}