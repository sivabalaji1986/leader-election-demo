package com.example.appa.config;

import com.example.appa.customer.CustomerWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class CustomerWebSocketConfig implements WebSocketConfigurer {

    private final CustomerWebSocketHandler handler;

    public CustomerWebSocketConfig(CustomerWebSocketHandler handler) {
        this.handler = handler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Customers connect here. They may be load-balanced to any instance.
        registry.addHandler(handler, "/ws/customer").setAllowedOrigins("*");
    }
}
