package com.upi.simple.crypto;

import org.springframework.stereotype.Component;

import java.security.PrivateKey;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class DeviceKeyStore {

    private final ConcurrentMap<UUID, PrivateKey> keys = new ConcurrentHashMap<>();

    public void store(UUID userId, PrivateKey privateKey) {
        keys.put(userId, privateKey);
    }

    public PrivateKey get(UUID userId) {
        PrivateKey key = keys.get(userId);
        if (key == null) {
            throw new IllegalStateException(
                    "No private key held for user " + userId + " — this demo key store is in-memory " +
                    "and is wiped on restart; re-register or re-run the demo seeder.");
        }
        return key;
    }

    public boolean has(UUID userId) {
        return keys.containsKey(userId);
    }
}
