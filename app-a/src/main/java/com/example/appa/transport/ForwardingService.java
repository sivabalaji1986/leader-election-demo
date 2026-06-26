package com.example.appa.transport;

import com.example.appa.AppProperties;
import com.example.appa.appb.AppBClient;
import com.example.appa.customer.CustomerWebSocketHandler;
import com.example.appa.leader.LeadershipManager;
import jakarta.annotation.PostConstruct;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Routes traffic between instances over Redis pub/sub.
 *
 *  - Every instance publishes customer requests to a shared "requests" topic.
 *  - Only the leader consumes them and sends to App-B.
 *  - The leader publishes App-B responses to the ORIGIN instance's private reply topic.
 *  - Each instance consumes its own reply topic and delivers to the customer.
 */
@Service
public class ForwardingService {

    private static final Logger log = LoggerFactory.getLogger(ForwardingService.class);
    private static final String REQUESTS_TOPIC = "app-b:requests";
    private static final String REPLY_TOPIC_PREFIX = "app-a:reply:";

    private final RedissonClient redisson;
    private final AppProperties props;
    private final LeadershipManager leadership;
    private final AppBClient appBClient;
    private final CustomerWebSocketHandler customerHandler;

    // Leader-only: remembers which instance a request came from, keyed by corrId.
    private final ConcurrentHashMap<String, String> requestOrigin = new ConcurrentHashMap<>();

    private RTopic requestsTopic;
    private RTopic myReplyTopic;

    public ForwardingService(RedissonClient redisson,
                             AppProperties props,
                             LeadershipManager leadership,
                             AppBClient appBClient,
                             CustomerWebSocketHandler customerHandler) {
        this.redisson = redisson;
        this.props = props;
        this.leadership = leadership;
        this.appBClient = appBClient;
        this.customerHandler = customerHandler;
    }

    @PostConstruct
    public void subscribe() {
        this.requestsTopic = redisson.getTopic(REQUESTS_TOPIC);
        this.myReplyTopic = redisson.getTopic(REPLY_TOPIC_PREFIX + props.getInstanceId());

        // All instances subscribe; only the leader acts on requests.
        requestsTopic.addListener(Envelope.class, (channel, env) -> onRequest(env));
        myReplyTopic.addListener(Envelope.class, (channel, env) -> onReply(env));
        log.info("[{}] Subscribed. Reply topic = {}{}",
                props.getInstanceId(), REPLY_TOPIC_PREFIX, props.getInstanceId());
    }

    /** Follower (or leader) side: publish a customer request for the leader to handle. */
    public void publishRequest(String corrId, String originInstanceId, String payload) {
        requestsTopic.publish(new Envelope(Envelope.Type.REQUEST, corrId, originInstanceId, payload));
    }

    /** Leader side: consume a request and send it on the single App-B connection. */
    private void onRequest(Envelope env) {
        if (!leadership.isLeader()) {
            return; // followers ignore
        }
        requestOrigin.put(env.getCorrId(), env.getOriginInstanceId());
        log.info("[{}] (leader) Forwarding to App-B corrId={} from origin={}",
                props.getInstanceId(), env.getCorrId(), env.getOriginInstanceId());
        appBClient.send(env.getCorrId(), env.getPayload());
    }

    /** Leader side: an App-B response arrived; route it back to the origin instance. */
    public void onAppBResponse(String corrId, String payload) {
        String origin = requestOrigin.remove(corrId);
        if (origin == null) {
            log.warn("[{}] No origin recorded for corrId={}; dropping response.",
                    props.getInstanceId(), corrId);
            return;
        }
        Envelope reply = new Envelope(Envelope.Type.REPLY, corrId, origin, payload);
        // Stamp who actually held the App-B connection (this instance = the leader).
        reply.setLeaderInstanceId(props.getInstanceId());
        redisson.getTopic(REPLY_TOPIC_PREFIX + origin).publish(reply);
    }

    /** Origin side: deliver the reply to the customer's WebSocket session. */
    private void onReply(Envelope env) {
        customerHandler.deliver(env.getCorrId(), env.getLeaderInstanceId(), env.getPayload());
    }
}
