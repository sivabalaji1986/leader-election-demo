package com.example.appa.transport;

/**
 * Message passed between App-A instances over Redis pub/sub.
 *
 * Forward (follower -> leader):  type=REQUEST, carries corrId, originInstanceId, payload.
 * Return  (leader  -> origin):   type=REPLY,   carries corrId, originInstanceId,
 *                                 leaderInstanceId (who talked to App-B), payload.
 */
public class Envelope {

    public enum Type { REQUEST, REPLY }

    private Type type;
    private String corrId;
    private String originInstanceId;
    private String leaderInstanceId;
    private String payload;

    public Envelope() { }

    public Envelope(Type type, String corrId, String originInstanceId, String payload) {
        this.type = type;
        this.corrId = corrId;
        this.originInstanceId = originInstanceId;
        this.payload = payload;
    }

    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }

    public String getCorrId() { return corrId; }
    public void setCorrId(String corrId) { this.corrId = corrId; }

    public String getOriginInstanceId() { return originInstanceId; }
    public void setOriginInstanceId(String originInstanceId) { this.originInstanceId = originInstanceId; }

    public String getLeaderInstanceId() { return leaderInstanceId; }
    public void setLeaderInstanceId(String leaderInstanceId) { this.leaderInstanceId = leaderInstanceId; }

    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }
}
