package com.upi.simple.mesh;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class MeshSimulatorService {

    private static final Logger log = LoggerFactory.getLogger(MeshSimulatorService.class);
    private final Map<String, VirtualDevice> devices = Collections.synchronizedMap(new LinkedHashMap<>());
    private final Map<String, List<String>> adjacency = new LinkedHashMap<>();

    public MeshSimulatorService() {
        devices.put("phone-alice", new VirtualDevice("phone-alice", false));
        devices.put("phone-stranger1", new VirtualDevice("phone-stranger1", false));
        devices.put("phone-stranger2", new VirtualDevice("phone-stranger2", false));
        devices.put("phone-bridge", new VirtualDevice("phone-bridge", true));

        adjacency.put("phone-alice", List.of("phone-stranger1", "phone-stranger2"));
        adjacency.put("phone-stranger1", List.of("phone-alice", "phone-stranger2", "phone-bridge"));
        adjacency.put("phone-stranger2", List.of("phone-alice", "phone-stranger1", "phone-bridge"));
        adjacency.put("phone-bridge", List.of("phone-stranger1", "phone-stranger2"));
    }

    public Collection<VirtualDevice> getDevices() {
        synchronized (devices) {
            return new ArrayList<>(devices.values());
        }
    }

    public List<String> getNeighbors(String deviceId) {
        return adjacency.getOrDefault(deviceId, List.of());
    }

    public List<MeshEdge> getLinks() {
        List<MeshEdge> links = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Map.Entry<String, List<String>> entry : adjacency.entrySet()) {
            String from = entry.getKey();
            for (String to : entry.getValue()) {
                String key = from.compareTo(to) < 0 ? from + "|" + to : to + "|" + from;
                if (seen.add(key)) {
                    links.add(new MeshEdge(from, to));
                }
            }
        }
        return links;
    }

    public void inject(String senderDeviceId, MeshPacket packet) {
        VirtualDevice sender = devices.get(senderDeviceId);
        if (sender == null) throw new IllegalArgumentException("Unknown device: " + senderDeviceId);
        sender.hold(packet);
        log.info("Packet {} injected at {} (TTL={})", packet.getPacketId().substring(0, 8), senderDeviceId, packet.getTtl());
    }

    public GossipResult gossipOnce() {
        List<PacketHop> hops = new ArrayList<>();
        List<VirtualDevice> deviceList = getDevices().stream().toList();
        Map<String, List<MeshPacket>> snapshot = new HashMap<>();
        for (VirtualDevice d : deviceList) snapshot.put(d.getDeviceId(), new ArrayList<>(d.getHeldPackets()));

        for (VirtualDevice src : deviceList) {
            List<String> neighbors = adjacency.getOrDefault(src.getDeviceId(), List.of());
            for (MeshPacket pkt : snapshot.get(src.getDeviceId())) {
                if (pkt.getTtl() <= 0) continue;
                for (String dstId : neighbors) {
                    VirtualDevice dst = devices.get(dstId);
                    if (dst == null || dst.holds(pkt.getPacketId())) continue;
                    int nextTtl = pkt.getTtl() - 1;
                    MeshPacket copy = new MeshPacket(
                            pkt.getPacketId(), nextTtl, pkt.getCreatedAt(), pkt.getCiphertext(), pkt.getRecipientSeal());
                    dst.hold(copy);
                    hops.add(new PacketHop(pkt.getPacketId().substring(0, 8), src.getDeviceId(), dst.getDeviceId(), nextTtl));
                }
            }
        }
        log.info("Gossip round complete: {} packet transfers", hops.size());
        return new GossipResult(hops.size(), snapshotMap(), hops);
    }

    public Map<String, Integer> snapshotMap() {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (VirtualDevice d : getDevices()) m.put(d.getDeviceId(), d.packetCount());
        return m;
    }

    public List<BridgeUpload> collectBridgeUploads() {
        List<BridgeUpload> out = new ArrayList<>();
        for (VirtualDevice d : getDevices()) {
            if (!d.hasInternet()) continue;
            for (MeshPacket pkt : d.getHeldPackets()) out.add(new BridgeUpload(d.getDeviceId(), pkt));
        }
        return out;
    }

    public void resetMesh() { getDevices().forEach(VirtualDevice::clear); }

    public record MeshEdge(String from, String to) {}
    public record PacketHop(String packetId, String fromDeviceId, String toDeviceId, int ttlRemaining) {}
    public record GossipResult(int transfers, Map<String, Integer> deviceCounts, List<PacketHop> hops) {}
    public record BridgeUpload(String bridgeNodeId, MeshPacket packet) {}
}
