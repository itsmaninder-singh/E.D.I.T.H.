package com.upi.api.controller;

import com.upi.api.dto.*;
import com.upi.application.offline.MeshPacket;
import com.upi.application.offline.OfflineIngestResult;
import com.upi.application.offline.SubmitOfflinePaymentService;
import com.upi.infra.crypto.ServerKeyHolder;
import com.upi.infra.mesh.MeshSimulatorService;
import com.upi.infra.mesh.OfflinePacketDemoService;
import com.upi.infra.mesh.VirtualDevice;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/offline")
@Tag(name = "Offline Payment Engine", description = "Server key, real ingest endpoint, and mesh simulator for demo/testing")
public class OfflineController {

    private final ServerKeyHolder serverKey;
    private final SubmitOfflinePaymentService submitOfflinePaymentService;
    private final MeshSimulatorService mesh;
    private final OfflinePacketDemoService demoService;

    public OfflineController(ServerKeyHolder serverKey,
                             SubmitOfflinePaymentService submitOfflinePaymentService,
                             MeshSimulatorService mesh,
                             OfflinePacketDemoService demoService) {
        this.serverKey = serverKey;
        this.submitOfflinePaymentService = submitOfflinePaymentService;
        this.mesh = mesh;
        this.demoService = demoService;
    }

    @GetMapping("/server-key")
    public ServerKeyResponse getServerPublicKey() {
        return new ServerKeyResponse(
                serverKey.getPublicKeyBase64(),
                "RSA-2048 / OAEP-SHA256",
                "RSA-OAEP encrypts an AES-256-GCM session key");
    }

    @PostMapping("/packets")
    public ResponseEntity<OfflineIngestResponse> ingest(@Valid @RequestBody OfflinePacketRequest request) {
        MeshPacket packet = new MeshPacket(
                request.packetId(), request.ttl(), request.createdAt(), request.ciphertext());
        OfflineIngestResult result = submitOfflinePaymentService.ingest(packet);
        return ResponseEntity.ok(new OfflineIngestResponse(
                result.outcome(), result.packetHash(), result.reason(),
                result.transactionId() == null ? null : result.transactionId().toString()));
    }

    @PostMapping("/demo/send")
    public ResponseEntity<Map<String, Object>> demoSend(@Valid @RequestBody CreateOfflinePacketRequest request) {
        MeshPacket packet = demoService.createPacket(
                request.senderVpa(), request.receiverVpa(), request.amount(),
                request.ttl() == null ? 5 : request.ttl());

        String startDevice = request.startDevice() == null ? "phone-alice" : request.startDevice();
        mesh.inject(startDevice, packet);

        return ResponseEntity.ok(Map.of(
                "packetId", packet.getPacketId(),
                "ciphertextPreview", packet.getCiphertext().substring(0, Math.min(64, packet.getCiphertext().length())) + "...",
                "ttl", packet.getTtl(),
                "injectedAt", startDevice
        ));
    }

    @GetMapping("/demo/mesh/state")
    public Map<String, Object> meshState() {
        List<Map<String, Object>> deviceData = new ArrayList<>();
        for (VirtualDevice d : mesh.getDevices()) {
            deviceData.add(Map.of(
                    "deviceId", d.getDeviceId(),
                    "hasInternet", d.hasInternet(),
                    "packetCount", d.packetCount(),
                    "packetIds", d.getHeldPackets().stream()
                            .map(p -> p.getPacketId().substring(0, 8)).toList()
            ));
        }
        return Map.of("devices", deviceData);
    }

    @PostMapping("/demo/mesh/gossip")
    public Map<String, Object> meshGossip() {
        MeshSimulatorService.GossipResult r = mesh.gossipOnce();
        return Map.of("transfers", r.transfers(), "deviceCounts", r.deviceCounts());
    }

    @PostMapping("/demo/mesh/flush")
    public Map<String, Object> meshFlush() {
        List<MeshSimulatorService.BridgeUpload> uploads = mesh.collectBridgeUploads();

        List<Map<String, Object>> results = new ArrayList<>();
        uploads.parallelStream().forEach(up -> {
            OfflineIngestResult r = submitOfflinePaymentService.ingest(up.packet());
            synchronized (results) {
                results.add(Map.of(
                        "bridgeNode", up.bridgeNodeId(),
                        "packetId", up.packet().getPacketId().substring(0, 8),
                        "outcome", r.outcome(),
                        "reason", r.reason() == null ? "" : r.reason(),
                        "transactionId", r.transactionId() == null ? "" : r.transactionId().toString()
                ));
            }
        });

        return Map.of("uploadsAttempted", uploads.size(), "results", results);
    }

    @PostMapping("/demo/mesh/reset")
    public Map<String, String> meshReset() {
        mesh.resetMesh();
        return Map.of("status", "mesh cleared");
    }
}
