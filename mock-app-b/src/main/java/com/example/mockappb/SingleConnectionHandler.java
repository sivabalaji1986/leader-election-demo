package com.example.mockappb;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Stand-in for App-B. App-B allows only ONE connection at any time, so this
 * handler accepts the first session and rejects every additional one. This is
 * what lets you prove that only the elected App-A leader is ever connected.
 */
@Component
public class SingleConnectionHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(SingleConnectionHandler.class);

    private final AtomicReference<WebSocketSession> active = new AtomicReference<>();
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        if (!active.compareAndSet(null, session)) {
            log.warn("REJECTED a second connection from {} -- App-B allows only one.", session.getRemoteAddress());
            session.close(new CloseStatus(4090, "App-B already has an active connection"));
            return;
        }
        log.info("ACCEPTED single connection from {} (id={})", session.getRemoteAddress(), session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String in = message.getPayload();
        String corrId = null;
        String payload = in;
        try {
            JsonNode node = mapper.readTree(in);
            corrId = node.path("corrId").asText(null);
            payload = node.path("payload").asText(in);
        } catch (Exception ignore) {
            // not JSON -- echo raw
        }
        ObjectNode resp = mapper.createObjectNode();
        if (corrId != null) resp.put("corrId", corrId);
        resp.put("payload", "App-B processed: " + payload);
        session.sendMessage(new TextMessage(resp.toString()));
        log.info("Handled request corrId={} payload='{}'", corrId, payload);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        if (active.compareAndSet(session, null)) {
            log.info("Active connection closed (id={}, status={}). App-B is now free.", session.getId(), status);
        }
    }
}
