package com.upi.application.offline.ports;

import com.upi.application.offline.OfflinePaymentPayload;

public interface OfflineCryptoPort {

    String hashCiphertext(String base64Ciphertext);

    OfflinePaymentPayload decrypt(String base64Ciphertext);

    String encrypt(OfflinePaymentPayload payload);
}
