package com.example.appa.leader;

import com.example.appa.AppProperties;
import com.example.appa.appb.AppBClient;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Elects a single leader across all App-A instances using a Redisson lock.
 * The instance that holds the lock is the only one allowed to open the
 * connection to App-B. If it dies, the lock lease expires and another
 * instance acquires it and reconnects.
 */
@Component
public class LeadershipManager {

    private static final Logger log = LoggerFactory.getLogger(LeadershipManager.class);
    private static final String LOCK_KEY = "app-b-leader-lock";
    // Human-readable "who is leader" key, purely so tools (the monitor) can show
    // the leader by instance-id. The actual election is the LOCK_KEY above.
    private static final String LEADER_KEY = "app-b:leader:current";

    private final RedissonClient redisson;
    private final AppProperties props;
    private final AppBClient appBClient;

    private volatile boolean leader = false;
    private volatile boolean running = true;
    private Thread electionThread;

    public LeadershipManager(RedissonClient redisson, AppProperties props, AppBClient appBClient) {
        this.redisson = redisson;
        this.props = props;
        this.appBClient = appBClient;
    }

    public boolean isLeader() {
        return leader;
    }

    @PostConstruct
    public void start() {
        electionThread = new Thread(this::runElection, "leader-election");
        electionThread.setDaemon(true);
        electionThread.start();
    }

    private void runElection() {
        RLock lock = redisson.getLock(LOCK_KEY);
        log.info("[{}] Waiting to become leader...", props.getInstanceId());
        try {
            // Blocks until this instance acquires the lock. The Redisson watchdog
            // keeps the lease alive while this JVM is running.
            lock.lockInterruptibly();
            becomeLeader();
            // Hold leadership until the app shuts down.
            while (running && !Thread.currentThread().isInterrupted()) {
                Thread.sleep(1000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
            loseLeadership();
        }
    }

    private void becomeLeader() {
        leader = true;
        log.info("[{}] ====> BECAME LEADER. Opening connection to App-B.", props.getInstanceId());
        appBClient.connect();
    }

    private void loseLeadership() {
        if (leader) {
            log.info("[{}] <==== LOST LEADERSHIP. Closing App-B connection.", props.getInstanceId());
        }
        leader = false;
        appBClient.disconnect();
        // Clear the "who is leader" key only if it still points at us.
        try {
            redisson.getBucket(LEADER_KEY, StringCodec.INSTANCE)
                    .compareAndSet(props.getInstanceId(), null);
        } catch (Exception ignore) {
        }
    }

    /**
     * While we are the leader, keep refreshing the human-readable leader key with
     * a TTL, so the monitor can show the current leader by instance-id and it
     * self-clears shortly after a leader dies.
     */
    @Scheduled(fixedDelay = 3000)
    public void publishLeaderIdentity() {
        if (leader) {
            redisson.getBucket(LEADER_KEY, StringCodec.INSTANCE)
                    .set(props.getInstanceId(), Duration.ofMillis(props.getLeaderLeaseMs()));
        }
    }

    @PreDestroy
    public void stop() {
        running = false;
        if (electionThread != null) {
            electionThread.interrupt();
            try {
                electionThread.join(2000);
            } catch (InterruptedException ignore) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
