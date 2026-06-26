package com.example.mockappb;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class AppBWebSocketConfig implements WebSocketConfigurer {

    private final SingleConnectionHandler handler;

    public AppBWebSocketConfig(SingleConnectionHandler handler) {
        this.handler = handler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // App-A connects here as a WebSocket client.
        registry.addHandler(handler, "/app-b").setAllowedOrigins("*");
    }
}
