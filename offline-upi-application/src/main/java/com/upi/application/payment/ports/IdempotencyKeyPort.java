package com.upi.application.payment.ports;

public interface IdempotencyKeyPort {
    boolean claim(String key);
}
