package com.upi.simple.controller;

import com.upi.simple.crypto.ServerKeyHolder;
import com.upi.simple.dto.*;
import com.upi.simple.mesh.MeshPacket;
import com.upi.simple.mesh.MeshSimulatorService;
import com.upi.simple.mesh.OfflinePacketDemoService;
import com.upi.simple.mesh.VirtualDevice;
import com.upi.simple.service.OfflineIngestResult;
import com.upi.simple.service.OfflinePaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/offline")
public class OfflineController {

    private final ServerKeyHolder serverKey;
    private final OfflinePaymentService offlinePaymentService;
    private final MeshSimulatorService mesh;
    private final OfflinePacketDemoService demoService;
    private final SimpMessagingTemplate messagingTemplate;

    public OfflineController(ServerKeyHolder serverKey, OfflinePaymentService offlinePaymentService,
                             MeshSimulatorService mesh, OfflinePacketDemoService demoService,
                             SimpMessagingTemplate messagingTemplate) {
        this.serverKey = serverKey;
        this.offlinePaymentService = offlinePaymentService;
        this.mesh = mesh;
        this.demoService = demoService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping("/server-key")
    public ServerKeyResponse getServerPublicKey() {
        return new ServerKeyResponse(serverKey.getPublicKeyBase64(),
                "RSA-2048 / OAEP-SHA256", "RSA-OAEP encrypts an AES-256-GCM session key");
    }

    @PostMapping("/packets")
    public ResponseEntity<OfflineIngestResponse> ingest(@Valid @RequestBody OfflinePacketRequest request) {
        MeshPacket packet = new MeshPacket(request.packetId(), request.ttl(), request.createdAt(), request.ciphertext(), request.recipientSeal());
        OfflineIngestResult r = offlinePaymentService.ingest(packet);
        return ResponseEntity.ok(new OfflineIngestResponse(r.outcome, r.packetHash, r.reason, r.transactionId));
    }

    @PostMapping("/demo/send")
    public ResponseEntity<Map<String, Object>> demoSend(@Valid @RequestBody CreateOfflinePacketRequest request) {
        MeshPacket packet = demoService.createPacket(request.senderVpa(), request.receiverVpa(),
                request.amount(), request.ttl() == null ? 5 : request.ttl());
        String startDevice = request.startDevice() == null ? "phone-alice" : request.startDevice();
        mesh.inject(startDevice, packet);
        Map<String, Object> body = Map.of(
                "packetId", packet.getPacketId(),
                "ciphertextPreview", packet.getCiphertext().substring(0, Math.min(64, packet.getCiphertext().length())) + "...",
                "recipientSeal", packet.getRecipientSeal() == null ? "" : packet.getRecipientSeal(),
                "ttl", packet.getTtl(), "injectedAt", startDevice);
        broadcastMeshEvent("INJECTED", body);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/demo/build-packet")
    public ResponseEntity<OfflinePacketRequest> buildPacket(@Valid @RequestBody CreateOfflinePacketRequest request) {
        MeshPacket packet = demoService.createPacket(request.senderVpa(), request.receiverVpa(),
                request.amount(), request.ttl() == null ? 5 : request.ttl());
        return ResponseEntity.ok(new OfflinePacketRequest(
                packet.getPacketId(), packet.getTtl(), packet.getCreatedAt(), packet.getCiphertext(), packet.getRecipientSeal()));
    }

    @GetMapping("/demo/mesh/state")
    public Map<String, Object> meshState() {
        List<Map<String, Object>> deviceData = new ArrayList<>();
        for (VirtualDevice d : mesh.getDevices()) {
            List<Map<String, Object>> packets = new ArrayList<>();
            for (MeshPacket p : d.getHeldPackets()) {
                Map<String, Object> pm = new LinkedHashMap<>();
                pm.put("packetId", p.getPacketId().substring(0, Math.min(8, p.getPacketId().length())));
                pm.put("ttl", p.getTtl());
                pm.put("recipientSeal", p.getRecipientSeal() == null ? "" : p.getRecipientSeal());
                pm.put("ciphertextPreview", p.getCiphertext().substring(0, Math.min(28, p.getCiphertext().length())) + "...");
                packets.add(pm);
            }
            Map<String, Object> dm = new LinkedHashMap<>();
            dm.put("deviceId", d.getDeviceId());
            dm.put("hasInternet", d.hasInternet());
            dm.put("packetCount", d.packetCount());
            dm.put("packetIds", d.getHeldPackets().stream().map(p -> p.getPacketId().substring(0, 8)).toList());
            dm.put("packets", packets);
            dm.put("neighbors", mesh.getNeighbors(d.getDeviceId()));
            deviceData.add(dm);
        }
        return Map.of("devices", deviceData, "links", mesh.getLinks());
    }

    @PostMapping("/demo/mesh/gossip")
    public Map<String, Object> meshGossip() {
        MeshSimulatorService.GossipResult r = mesh.gossipOnce();
        Map<String, Object> body = Map.of(
                "transfers", r.transfers(),
                "deviceCounts", r.deviceCounts(),
                "hops", r.hops());
        broadcastMeshEvent("GOSSIP", body);
        return body;
    }

    @PostMapping("/demo/mesh/flush")
    public Map<String, Object> meshFlush() {
        List<MeshSimulatorService.BridgeUpload> uploads = mesh.collectBridgeUploads();
        List<Map<String, Object>> results = new ArrayList<>();
        uploads.parallelStream().forEach(up -> {
            OfflineIngestResult r = offlinePaymentService.ingest(up.packet());
            synchronized (results) {
                results.add(Map.of(
                        "bridgeNode", up.bridgeNodeId(), "packetId", up.packet().getPacketId().substring(0, 8),
                        "outcome", r.outcome, "reason", r.reason == null ? "" : r.reason,
                        "transactionId", r.transactionId == null ? "" : r.transactionId));
            }
        });
        Map<String, Object> body = Map.of("uploadsAttempted", uploads.size(), "results", results);
        broadcastMeshEvent("FLUSH", body);
        return body;
    }

    @PostMapping("/demo/mesh/reset")
    public Map<String, String> meshReset() {
        mesh.resetMesh();
        Map<String, String> body = Map.of("status", "mesh cleared");
        broadcastMeshEvent("RESET", body);
        return body;
    }

    private void broadcastMeshEvent(String type, Object payload) {
        try {
            messagingTemplate.convertAndSend("/topic/mesh", Map.of(
                    "type", type,
                    "timestamp", System.currentTimeMillis(),
                    "payload", payload));
        } catch (Exception ignored) {
        }
    }
}
