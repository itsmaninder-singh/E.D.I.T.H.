package com.upi.simple.crypto;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.Files;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Component
public class ServerKeyHolder {

    private static final Logger log = LoggerFactory.getLogger(ServerKeyHolder.class);

    @Value("${upi.server.key-path:keys/server_rsa.key}")
    private String keyFilePath = "keys/server_rsa.key";

    @Value("${upi.server.key-data:}")
    private String keyData;

    private KeyPair keyPair;

    @PostConstruct
    public void init() throws Exception {
        if (keyData != null && !keyData.isBlank()) {
            try {
                KeyPair loaded = parseKeyPair(keyData);
                if (loaded != null) {
                    this.keyPair = loaded;
                    log.info("Loaded offline-payment server RSA keypair from SERVER_RSA_KEY environment variable");
                    return;
                }
            } catch (Exception ex) {
                log.warn("Could not load key from SERVER_RSA_KEY: {}. Falling back to file/generated key.", ex.getMessage());
            }
        }

        if (keyFilePath != null && !keyFilePath.isBlank()) {
            File keyFile = new File(keyFilePath);
            if (keyFile.exists()) {
                try {
                    String content = Files.readString(keyFile.toPath());
                    KeyPair loaded = parseKeyPair(content);
                    if (loaded != null) {
                        this.keyPair = loaded;
                        log.info("Loaded persistent offline-payment server RSA keypair from {}", keyFilePath);
                        return;
                    }
                } catch (Exception ex) {
                    log.warn("Could not load existing key from {}: {}. Generating new key.", keyFilePath, ex.getMessage());
                }
            }
        }

        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        this.keyPair = gen.generateKeyPair();

        if (keyFilePath != null && !keyFilePath.isBlank()) {
            try {
                File keyFile = new File(keyFilePath);
                if (keyFile.getParentFile() != null) {
                    keyFile.getParentFile().mkdirs();
                }
                String pubB64 = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
                String privB64 = Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded());
                Files.writeString(keyFile.toPath(), pubB64 + "---SPLIT---" + privB64);
                log.info("Persisted new offline-payment server RSA keypair to {}", keyFilePath);
            } catch (Exception e) {
                log.warn("Could not persist key to {}: {}", keyFilePath, e.getMessage());
            }
        }
    }

    private KeyPair parseKeyPair(String content) throws Exception {
        String[] parts = content.split("---SPLIT---");
        if (parts.length != 2) {
            return null;
        }
        byte[] pubBytes = Base64.getDecoder().decode(parts[0].trim());
        byte[] privBytes = Base64.getDecoder().decode(parts[1].trim());
        KeyFactory kf = KeyFactory.getInstance("RSA");
        PublicKey pub = kf.generatePublic(new X509EncodedKeySpec(pubBytes));
        PrivateKey priv = kf.generatePrivate(new PKCS8EncodedKeySpec(privBytes));
        return new KeyPair(pub, priv);
    }

    public PublicKey getPublicKey() { return keyPair.getPublic(); }
    public PrivateKey getPrivateKey() { return keyPair.getPrivate(); }

    public String getPublicKeyBase64() {
        return Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
    }
}
