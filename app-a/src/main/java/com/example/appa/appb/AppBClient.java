package com.example.appa.appb;

import com.example.appa.AppProperties;
import com.example.appa.transport.ForwardingService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.concurrent.TimeUnit;

/**
 * The single client connection to App-B. Only opened by the elected leader.
 */
@Component
public class AppBClient extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(AppBClient.class);

    private final AppProperties props;
    private final ForwardingService forwarding;
    private final ObjectMapper mapper = new ObjectMapper();

    private volatile WebSocketSession session;

    public AppBClient(AppProperties props, @Lazy ForwardingService forwarding) {
        this.props = props;
        this.forwarding = forwarding;
    }

    public synchronized void connect() {
        if (session != null && session.isOpen()) {
            return;
        }
        try {
            StandardWebSocketClient client = new StandardWebSocketClient();
            this.session = client.execute(this, props.getAppBUrl())
                    .get(5, TimeUnit.SECONDS);
            log.info("Connected to App-B at {} (session={})", props.getAppBUrl(), session.getId());
        } catch (Exception e) {
            this.session = null;
            log.error("Failed to connect to App-B at {}: {}", props.getAppBUrl(), e.toString());
        }
    }

    public synchronized void disconnect() {
        if (session != null) {
            try {
                session.close(CloseStatus.NORMAL);
            } catch (Exception ignore) {
            }
            session = null;
            log.info("Disconnected from App-B.");
        }
    }

    public boolean isConnected() {
        WebSocketSession s = this.session;
        return s != null && s.isOpen();
    }

    /** Send a forwarded customer request to App-B. */
    public synchronized void send(String corrId, String payload) {
        if (!isConnected()) {
            log.warn("Cannot send to App-B (not connected). Dropping corrId={}", corrId);
            return;
        }
        try {
            ObjectNode out = mapper.createObjectNode();
            out.put("corrId", corrId);
            out.put("payload", payload);
            session.sendMessage(new TextMessage(out.toString()));
        } catch (Exception e) {
            log.error("Error sending to App-B corrId={}: {}", corrId, e.toString());
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession s, TextMessage message) {
        try {
            JsonNode node = mapper.readTree(message.getPayload());
            String corrId = node.path("corrId").asText(null);
            String payload = node.path("payload").asText("");
            forwarding.onAppBResponse(corrId, payload);
        } catch (Exception e) {
            log.error("Error handling App-B response: {}", e.toString());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession s, CloseStatus status) {
        log.warn("App-B connection closed: {}", status);
        this.session = null;
    }
}
