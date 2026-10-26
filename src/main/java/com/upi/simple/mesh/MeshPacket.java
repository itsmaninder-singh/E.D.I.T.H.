package com.upi.simple.mesh;

public class MeshPacket {

    private String packetId;
    private int ttl;
    private Long createdAt;
    private String ciphertext;
    private String recipientSeal;

    public MeshPacket() {}

    public MeshPacket(String packetId, int ttl, Long createdAt, String ciphertext) {
        this(packetId, ttl, createdAt, ciphertext, null);
    }

    public MeshPacket(String packetId, int ttl, Long createdAt, String ciphertext, String recipientSeal) {
        this.packetId = packetId;
        this.ttl = ttl;
        this.createdAt = createdAt;
        this.ciphertext = ciphertext;
        this.recipientSeal = recipientSeal;
    }

    public String getPacketId() { return packetId; }
    public void setPacketId(String packetId) { this.packetId = packetId; }
    public int getTtl() { return ttl; }
    public void setTtl(int ttl) { this.ttl = ttl; }
    public Long getCreatedAt() { return createdAt; }
    public void setCreatedAt(Long createdAt) { this.createdAt = createdAt; }
    public String getCiphertext() { return ciphertext; }
    public void setCiphertext(String ciphertext) { this.ciphertext = ciphertext; }
    public String getRecipientSeal() { return recipientSeal; }
    public void setRecipientSeal(String recipientSeal) { this.recipientSeal = recipientSeal; }
}
