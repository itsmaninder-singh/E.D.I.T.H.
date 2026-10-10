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

        UserSigningKey record = userSigningKeyRepository.findByUserId(userId).orElse(null);
        if (record != null && record.getPrivateKey() != null) {
            deviceKeyStore.store(userId, EcKeyGenerator.decodePrivateKey(record.getPrivateKey()));
            return record.getPrivateKey();
        }

        if (record == null) {
            record = new UserSigningKey();
            record.setUserId(userId);
        }

        KeyPair keyPair = EcKeyGenerator.generate();
        record.setPublicKey(EcKeyGenerator.encodePublicKey(keyPair.getPublic()));
        record.setPrivateKey(EcKeyGenerator.encodePrivateKey(keyPair.getPrivate()));
        userSigningKeyRepository.save(record);

        deviceKeyStore.store(userId, keyPair.getPrivate());
        return record.getPrivateKey();
    }
}
