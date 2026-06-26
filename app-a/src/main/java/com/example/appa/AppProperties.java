package com.example.appa;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /** Unique id for this App-A instance. */
    private String instanceId;
    /** Redisson address, e.g. redis://127.0.0.1:6379 */
    private String redisAddress = "redis://127.0.0.1:6379";
    /** App-B WebSocket URL. */
    private String appBUrl = "ws://127.0.0.1:9000/app-b";
    /** Leader lock lease in milliseconds. */
    private long leaderLeaseMs = 10000;

    public String getInstanceId() { return instanceId; }
    public void setInstanceId(String instanceId) { this.instanceId = instanceId; }

    public String getRedisAddress() { return redisAddress; }
    public void setRedisAddress(String redisAddress) { this.redisAddress = redisAddress; }

    public String getAppBUrl() { return appBUrl; }
    public void setAppBUrl(String appBUrl) { this.appBUrl = appBUrl; }

    public long getLeaderLeaseMs() { return leaderLeaseMs; }
    public void setLeaderLeaseMs(long leaderLeaseMs) { this.leaderLeaseMs = leaderLeaseMs; }
}
