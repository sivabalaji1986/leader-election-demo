package com.example.appa.customer;

import com.example.appa.AppProperties;
import com.example.appa.transport.ForwardingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Customer-facing WebSocket endpoint. Customers may land on ANY instance.
 * This instance owns the customer session, tags each request with a
 * correlation id, and forwards it. Replies are routed back here by corrId.
 */
@Component
public class CustomerWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(CustomerWebSocketHandler.class);

    private final AppProperties props;
    private final ForwardingService forwarding;

    private final ConcurrentHashMap<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> corrToSession = new ConcurrentHashMap<>();
    private final ObjectMapper mapper = new ObjectMapper();

    public CustomerWebSocketHandler(AppProperties props, @Lazy ForwardingService forwarding) {
        this.props = props;
        this.forwarding = forwarding;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.put(session.getId(), session);
        log.info("Customer connected to [{}] (session={})", props.getInstanceId(), session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        String corrId = UUID.randomUUID().toString();
        corrToSession.put(corrId, session.getId());
        log.info("[{}] Received from customer (session={}), corrId={}: '{}'",
                props.getInstanceId(), session.getId(), corrId, message.getPayload());
        // Forward to whichever instance is the App-B leader.
        forwarding.publishRequest(corrId, props.getInstanceId(), message.getPayload());
    }

    /** Called when a reply for one of our customers comes back. */
    public void deliver(String corrId, String leaderInstanceId, String appBResponse) {
        String sessionId = corrToSession.remove(corrId);
        if (sessionId == null) {
            return; // not ours
        }
        WebSocketSession session = sessions.get(sessionId);
        if (session != null && session.isOpen()) {
            try {
                // Wrap App-B's response with routing info so the customer can see
                // which instance served them and which instance owns App-B.
                ObjectNode out = mapper.createObjectNode();
                out.put("servedByInstance", props.getInstanceId());   // the instance the customer hit
                out.put("leaderInstance", leaderInstanceId);          // the instance connected to App-B
                out.put("appBResponse", appBResponse);                // what App-B sent back
                out.put("corrId", corrId);
                session.sendMessage(new TextMessage(out.toString()));
                log.info("[{}] Delivered reply to customer (session={}), corrId={}, leader={}",
                        props.getInstanceId(), sessionId, corrId, leaderInstanceId);
            } catch (Exception e) {
                log.error("Failed to deliver reply corrId={}: {}", corrId, e.toString());
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
        log.info("Customer disconnected (session={})", session.getId());
    }
}
