package com.upi.simple.state;

public enum TransactionState {
    CREATED,
    SIGNED,
    ENCRYPTED,
    RELAYED,
    RECEIVED,
    VERIFIED,
    SETTLING,
    SUCCESS,
    FAILED,
    REVERSED,
    EXPIRED
}
