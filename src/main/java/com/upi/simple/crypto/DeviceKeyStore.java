package com.upi.simple.crypto;

import com.upi.simple.entity.UserSigningKey;
import com.upi.simple.repository.UserSigningKeyRepository;
import org.springframework.stereotype.Component;

import java.security.PrivateKey;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class DeviceKeyStore {

    private final ConcurrentMap<UUID, PrivateKey> keys = new ConcurrentHashMap<>();
    private final UserSigningKeyRepository userSigningKeyRepository;

    public DeviceKeyStore(UserSigningKeyRepository userSigningKeyRepository) {
        this.userSigningKeyRepository = userSigningKeyRepository;
    }

    public void store(UUID userId, PrivateKey privateKey) {
        keys.put(userId, privateKey);
    }

    public PrivateKey get(UUID userId) {
        PrivateKey key = keys.get(userId);
        if (key != null) {
            return key;
        }

        if (userSigningKeyRepository != null) {
            UserSigningKey record = userSigningKeyRepository.findByUserId(userId).orElse(null);
            if (record != null && record.getPrivateKey() != null) {
                PrivateKey restored = EcKeyGenerator.decodePrivateKey(record.getPrivateKey());
                keys.put(userId, restored);
                return restored;
            }
        }

        throw new IllegalStateException(
                "No private key held for user " + userId + " — key could not be found in memory or database.");
    }

    public boolean has(UUID userId) {
        if (keys.containsKey(userId)) {
            return true;
        }
        if (userSigningKeyRepository != null) {
            return userSigningKeyRepository.findByUserId(userId)
                    .map(k -> k.getPrivateKey() != null)
                    .orElse(false);
        }
        return false;
    }
}
