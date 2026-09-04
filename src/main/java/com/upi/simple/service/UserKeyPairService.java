package com.upi.simple.service;

import com.upi.simple.crypto.DeviceKeyStore;
import com.upi.simple.crypto.EcKeyGenerator;
import com.upi.simple.entity.UserSigningKey;
import com.upi.simple.repository.UserSigningKeyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.KeyPair;
import java.util.UUID;

@Service
public class UserKeyPairService {

    private final UserSigningKeyRepository userSigningKeyRepository;
    private final DeviceKeyStore deviceKeyStore;

    public UserKeyPairService(UserSigningKeyRepository userSigningKeyRepository, DeviceKeyStore deviceKeyStore) {
        this.userSigningKeyRepository = userSigningKeyRepository;
        this.deviceKeyStore = deviceKeyStore;
    }


    @Transactional
    public String ensureDeviceKeyAvailable(UUID userId) {
        if (deviceKeyStore.has(userId)) {
            return null;
        }

        KeyPair keyPair = EcKeyGenerator.generate();
        UserSigningKey record = userSigningKeyRepository.findByUserId(userId).orElseGet(UserSigningKey::new);
        record.setUserId(userId);
        record.setPublicKey(EcKeyGenerator.encodePublicKey(keyPair.getPublic()));
        userSigningKeyRepository.save(record);

        deviceKeyStore.store(userId, keyPair.getPrivate());
        return EcKeyGenerator.encodePrivateKey(keyPair.getPrivate());
    }
}
