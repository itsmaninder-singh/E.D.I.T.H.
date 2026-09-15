package com.upi.simple.security;

public final class DeviceContext {

    private static final ThreadLocal<String> CURRENT_DEVICE_ID = new ThreadLocal<>();

    private DeviceContext() {}

    public static void set(String deviceId) {
        CURRENT_DEVICE_ID.set(deviceId);
    }

    public static String get() {
        return CURRENT_DEVICE_ID.get();
    }

    public static void clear() {
        CURRENT_DEVICE_ID.remove();
    }
}
